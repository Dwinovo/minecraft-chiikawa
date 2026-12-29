package com.dwinovo.chiikawa.episode;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.util.ExtraCodecs;

/**
 * One of the series' stories as the pets play it out, loaded from
 * {@code data/<namespace>/pet_episode/<id>.json} by {@link EpisodeDefinitions#KIND}: what sets it off, the roles, what
 * each does stage by stage, and its limits.
 *
 * @param trigger what sets it off
 * @param roles the roles, by the name the stages call them
 * @param stages what happens, in order
 * @param maxTicks the longest it lasts before it is called off
 * @param cooldownTicks how long the same pets leave it alone once it has been performed
 * @param retryTicks how long they leave it alone when it was called off before that, such as turned down
 */
public record EpisodeDefinition(EpisodeTrigger trigger, Map<String, EpisodeRole> roles, List<EpisodeStage> stages,
        int maxTicks, int cooldownTicks, int retryTicks) {
    public static final Codec<EpisodeDefinition> CODEC = ExtraCodecs.validate(RecordCodecBuilder.<EpisodeDefinition>create(instance -> instance.group(
        EpisodeTrigger.CODEC.fieldOf("trigger").forGetter(EpisodeDefinition::trigger),
        Codec.unboundedMap(Codec.STRING, EpisodeRole.CODEC).fieldOf("roles").forGetter(EpisodeDefinition::roles),
        ExtraCodecs.nonEmptyList(EpisodeStage.CODEC.listOf()).fieldOf("stages").forGetter(EpisodeDefinition::stages),
        ExtraCodecs.POSITIVE_INT.fieldOf("max_ticks").forGetter(EpisodeDefinition::maxTicks),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("cooldown_ticks").forGetter(EpisodeDefinition::cooldownTicks),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("retry_ticks").forGetter(EpisodeDefinition::retryTicks)
    ).apply(instance, EpisodeDefinition::new)), EpisodeDefinition::checked);

    public EpisodeDefinition {
        roles = ImmutableMap.copyOf(roles);
        stages = List.copyOf(stages);
    }

    /** @return the role of that name */
    public EpisodeRole role(String name) {
        return roles.get(name);
    }

    /** @return the roles whose pets are taken into the episode */
    public Set<String> boundRoles() {
        return roles.entrySet().stream().filter(entry -> entry.getValue().bound()).map(Map.Entry::getKey)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** @return the parts the role does, stage by stage */
    public List<EpisodePart> partsOf(String role) {
        return stages.stream().flatMap(stage -> stage.actionOf(role).parts().stream()).toList();
    }

    /** @return whether the role ever walks up to another */
    public boolean walks(String role) {
        return stages.stream().anyMatch(stage -> stage.actionOf(role).approach().isPresent());
    }

    /**
     * @return the role that one of this role has its eyes on: the one it walks up to, else the lead, and for the lead the
     *         first of the others
     */
    public String companionOf(String role) {
        return stages.stream().flatMap(stage -> stage.actionOf(role).approach().stream())
            .map(RoleAction.Approach::to).findFirst()
            .orElseGet(() -> role.equals(trigger.lead())
                ? roles.keySet().stream().filter(other -> !other.equals(role)).findFirst().orElse(role)
                : trigger.lead());
    }

    /** What the parts of a file have to agree on. */
    private static DataResult<EpisodeDefinition> checked(EpisodeDefinition definition) {
        EpisodeRole lead = definition.role(definition.trigger.lead());
        if (lead == null || !lead.bound()) {
            return DataResult.error(() -> "the trigger's lead " + definition.trigger.lead() + " must be a bound role");
        }
        for (Map.Entry<String, EpisodeRole> role : definition.roles.entrySet()) {
            if (role.getValue().bound() && role.getValue().priority() <= 0) {
                return DataResult.error(() -> "the bound role " + role.getKey() + " needs a priority");
            }
        }
        for (EpisodeStage stage : definition.stages) {
            for (Map.Entry<String, RoleAction> entry : stage.roles().entrySet()) {
                String name = entry.getKey();
                if (!definition.boundRoles().contains(name)) {
                    return DataResult.error(() -> "a stage gives " + name + " something to do, which is no bound role");
                }
                RoleAction action = entry.getValue();
                if (action.approach().map(RoleAction.Approach::to)
                        .filter(to -> to.equals(name) || !definition.roles.containsKey(to)).isPresent()) {
                    return DataResult.error(() -> name + " walks up to no other role");
                }
                for (EpisodePart part : action.parts()) {
                    if (part instanceof EpisodePart.HandOver handOver
                            && (handOver.to().equals(name) || !definition.boundRoles().contains(handOver.to()))) {
                        return DataResult.error(() -> name + " hands over to no other bound role");
                    }
                }
            }
        }
        return DataResult.success(definition);
    }
}
