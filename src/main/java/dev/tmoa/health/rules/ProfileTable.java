package dev.tmoa.health.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The damage profiles sorted by damage type, built once when data is loaded. A hit costs one look into a map and mostly
 * one or two comparisons, however many profiles and mods there are. D, E and I are the damage types, entity types and
 * items of the game, compared by identity.
 */
public final class ProfileTable<D, E, I> {
    /** Null sets match everything. */
    private record Row<E, I>(Profile profile, Set<E> attackers, Set<I> weapons) {
    }

    private final Map<D, List<Row<E, I>>> byType = new IdentityHashMap<>();
    /** For damage types that are not registered. */
    private final List<Row<E, I>> others = new ArrayList<>();

    /**
     * @param profiles the most important first
     * @param types    all damage types
     * @param damage   what a name or #tag means, empty when it is not installed. The same for attackers and weapons.
     */
    public ProfileTable(List<Profile> profiles, Collection<D> types, Function<String, Collection<D>> damage,
            Function<String, Collection<E>> attacker, Function<String, Collection<I>> weapon) {
        for (D type : types) {
            byType.put(type, new ArrayList<>());
        }
        for (Profile profile : profiles) {
            Row<E, I> row = new Row<>(profile, resolve(profile.attackers(), attacker), resolve(profile.weapons(), weapon));
            if (row.attackers != null && row.attackers.isEmpty() || row.weapons != null && row.weapons.isEmpty()) {
                continue;
            }
            Set<D> wanted = resolve(profile.damageTypes(), damage);
            if (wanted == null) {
                add(others, row);
            }
            for (D type : wanted == null ? types : wanted) {
                List<Row<E, I>> rows = byType.get(type);
                if (rows != null) {
                    add(rows, row);
                }
            }
        }
    }

    /** Nothing can follow a row that matches everything. */
    private static <E, I> void add(List<Row<E, I>> rows, Row<E, I> row) {
        if (rows.isEmpty() || rows.getLast().attackers != null || rows.getLast().weapons != null) {
            rows.add(row);
        }
    }

    private static <T> Set<T> resolve(List<String> names, Function<String, Collection<T>> meaning) {
        if (names.isEmpty()) {
            return null;
        }
        Set<T> found = Collections.newSetFromMap(new IdentityHashMap<>());
        names.forEach(name -> found.addAll(meaning.apply(name)));
        return found;
    }

    /** Attacker and weapon may be null. Returns null when no profile matches. */
    public Profile find(D type, E attacker, I weapon) {
        List<Row<E, I>> rows = byType.getOrDefault(type, others);
        for (int i = 0; i < rows.size(); i++) {
            Row<E, I> row = rows.get(i);
            if ((row.attackers == null || attacker != null && row.attackers.contains(attacker))
                    && (row.weapons == null || weapon != null && row.weapons.contains(weapon))) {
                return row.profile;
            }
        }
        return null;
    }
}
