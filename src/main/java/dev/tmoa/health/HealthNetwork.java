package dev.tmoa.health;

import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.rules.BodyWire;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.treatment.Treatments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Everything that server and client tell each other. The client asks, the server decides. */
@EventBusSubscriber(modid = HealthMod.ID)
public final class HealthNetwork {
    /** Treatments take this much longer with cold hands. */
    public static final double CLUMSY = 1.4;
    /** A body has at most ten wounds and four old dressings on each of 13 parts, with nine numbers each. */
    private static final int LONGEST = 2048;
    /** Square of the distance in blocks from which another player can be looked at. */
    private static final double REACH = 36;

    private HealthNetwork() {
    }

    /** What the client side does with news. Set by the client, so that common code never loads a client class. */
    public interface Receiver {
        void body(int entity, int[] body, float condition);

        void progress(int treatment, int ticks);

        void open(int entity);

        void signs(int entity, int signs);
    }

    /** On a dedicated server nobody listens. */
    public static volatile Receiver receiver = new Receiver() {
        @Override
        public void body(int entity, int[] body, float condition) {
        }

        @Override
        public void progress(int treatment, int ticks) {
        }

        @Override
        public void open(int entity) {
        }

        @Override
        public void signs(int entity, int signs) {
        }
    };

    // Messages

    private static final StreamCodec<RegistryFriendlyByteBuf, int[]> NUMBERS =
            StreamCodec.of((buf, body) -> buf.writeVarIntArray(body), buf -> buf.readVarIntArray(LONGEST));

    /** A body, own or of a patient. Condition is the share of full health and only matters for others. */
    public record BodyNews(int entity, int[] body, float condition) implements CustomPacketPayload {
        public static final Type<BodyNews> TYPE = new Type<>(HealthMod.id("body"));
        static final StreamCodec<RegistryFriendlyByteBuf, BodyNews> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BodyNews::entity,
                NUMBERS, BodyNews::body,
                ByteBufCodecs.FLOAT, BodyNews::condition, BodyNews::new);

        @Override
        public Type<BodyNews> type() {
            return TYPE;
        }
    }

    /** A treatment starts, or ends when treatment is -1. */
    public record Progress(int treatment, int ticks) implements CustomPacketPayload {
        public static final Type<Progress> TYPE = new Type<>(HealthMod.id("progress"));
        static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Progress::treatment,
                ByteBufCodecs.VAR_INT, Progress::ticks, Progress::new);

        @Override
        public Type<Progress> type() {
            return TYPE;
        }
    }

    /** Opens the screen of another player. */
    public record Open(int entity) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(HealthMod.id("open"));
        static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::entity, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Trembling, sweat, a cough and a sneeze of any player in sight. Sent only when it changes. */
    public record Signs(int entity, int signs) implements CustomPacketPayload {
        public static final Type<Signs> TYPE = new Type<>(HealthMod.id("signs"));
        static final StreamCodec<RegistryFriendlyByteBuf, Signs> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Signs::entity,
                ByteBufCodecs.VAR_INT, Signs::signs, Signs::new);

        @Override
        public Type<Signs> type() {
            return TYPE;
        }
    }

    /** The open screen of another player asks for news once per second. */
    public record Look(int entity) implements CustomPacketPayload {
        public static final Type<Look> TYPE = new Type<>(HealthMod.id("look"));
        static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Look::entity, Look::new);

        @Override
        public Type<Look> type() {
            return TYPE;
        }
    }

    /** treatment -1 stops the treatment under way. */
    public record Treat(int entity, int treatment, int part, int wound) implements CustomPacketPayload {
        public static final Type<Treat> TYPE = new Type<>(HealthMod.id("treat"));
        static final StreamCodec<RegistryFriendlyByteBuf, Treat> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Treat::entity,
                ByteBufCodecs.VAR_INT, Treat::treatment,
                ByteBufCodecs.VAR_INT, Treat::part,
                ByteBufCodecs.VAR_INT, Treat::wound, Treat::new);

        @Override
        public Type<Treat> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        // A client with another version of the mod is turned away at login with a clear message.
        PayloadRegistrar registrar = event.registrar(ModList.get().getModFileById(HealthMod.ID).versionString());
        registrar.playToClient(BodyNews.TYPE, BodyNews.CODEC, (news, context) -> receiver.body(news.entity, news.body, news.condition));
        registrar.playToClient(Progress.TYPE, Progress.CODEC, (news, context) -> receiver.progress(news.treatment, news.ticks));
        registrar.playToClient(Open.TYPE, Open.CODEC, (news, context) -> receiver.open(news.entity));
        registrar.playToClient(Signs.TYPE, Signs.CODEC, (news, context) -> receiver.signs(news.entity, news.signs));
        registrar.playToServer(Look.TYPE, Look.CODEC, (look, context) -> look((ServerPlayer) context.player(), look));
        registrar.playToServer(Treat.TYPE, Treat.CODEC, (treat, context) -> treat((ServerPlayer) context.player(), treat));
    }

    // What clients ask for. Nothing in it can be trusted.

    private static void look(ServerPlayer viewer, Look look) {
        ServerPlayer patient = patient(viewer, look.entity);
        if (patient != null && patient != viewer) {
            PacketDistributor.sendToPlayer(viewer, news(patient, patient.getData(HealthMod.BODY)));
        }
    }

    private static void treat(ServerPlayer giver, Treat treat) {
        if (treat.treatment < 0) {
            Treatments.stop(giver, giver.getData(HealthMod.BODY));
            return;
        }
        ServerPlayer patient = patient(giver, treat.entity);
        if (patient != null && treat.treatment < Treatment.ALL.length && treat.part >= 0 && treat.part < Part.ALL.length) {
            Treatments.start(giver, patient, Treatment.ALL[treat.treatment], Part.ALL[treat.part], treat.wound);
        }
    }

    /** The player with this entity id if the viewer may look at them, or else null. */
    private static ServerPlayer patient(Player viewer, int entity) {
        if (entity == viewer.getId()) {
            return (ServerPlayer) viewer;
        }
        boolean allowed = HealthConfig.TREAT_OTHERS.get() && viewer.level().getEntity(entity) instanceof ServerPlayer other
                && other.distanceToSqr(viewer) <= REACH;
        return allowed ? (ServerPlayer) viewer.level().getEntity(entity) : null;
    }

    /** Crouch and use an empty hand on another player to see their wounds. */
    @SubscribeEvent
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer patient
                && event.getHand() == InteractionHand.MAIN_HAND && viewer.getMainHandItem().isEmpty() && viewer.isCrouching()
                && !viewer.isFakePlayer() && HealthConfig.TREAT_OTHERS.get()) {
            PacketDistributor.sendToPlayer(viewer, new Open(patient.getId()));
            PacketDistributor.sendToPlayer(viewer, news(patient, patient.getData(HealthMod.BODY)));
        }
    }

    // What the server tells

    private static BodyNews news(ServerPlayer player, PlayerBody state) {
        return new BodyNews(player.getId(), BodyWire.encode(state.body, Tuning.active), player.getHealth() / player.getMaxHealth());
    }

    /** Sends the body when it looks different from the last time. */
    public static void sync(ServerPlayer player, PlayerBody state) {
        BodyNews news = news(player, state);
        if (state.sent == null || !BodyWire.same(news.body, state.sent)) {
            state.sent = news.body;
            PacketDistributor.sendToPlayer(player, news);
        }
    }

    /** @param treatment null when the treatment has ended */
    public static void progress(ServerPlayer player, Treatment treatment, int ticks) {
        PacketDistributor.sendToPlayer(player, new Progress(treatment == null ? -1 : treatment.ordinal(), ticks));
    }
}
