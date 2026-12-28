package dev.tmoa.health.client;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.item.HealthItems;
import dev.tmoa.health.ui.Outfit;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The clothes on the body. The game poses and draws them like every armour; only the shape is ours, see {@link Outfit}. */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class OutfitModels {
    private OutfitModels() {
    }

    @SubscribeEvent
    static void register(RegisterClientExtensionsEvent event) {
        for (Outfit outfit : Outfit.ALL) {
            event.registerItem(new IClientItemExtensions() {
                private HumanoidModel<LivingEntity> model;

                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot,
                        HumanoidModel<?> usual) {
                    if (model == null) {
                        model = build(outfit);
                    }
                    return model;
                }
            }, HealthItems.of(outfit).get());
        }
    }

    /** Only the limbs that this piece covers have boxes. The rest is there because the game asks for it. */
    static HumanoidModel<LivingEntity> build(Outfit outfit) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (Outfit.Limb limb : Outfit.Limb.ALL) {
            CubeListBuilder cubes = CubeListBuilder.create();
            for (Outfit.Box b : outfit.boxes) {
                if (b.limb() == limb) {
                    cubes.texOffs(b.u(), b.v()).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d(), new CubeDeformation(b.grow()));
                }
            }
            mesh.getRoot().addOrReplaceChild(limb.id, cubes, PartPose.offset(limb.x, limb.y, limb.z));
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, Outfit.SHEET, Outfit.SHEET).bakeRoot());
    }
}
