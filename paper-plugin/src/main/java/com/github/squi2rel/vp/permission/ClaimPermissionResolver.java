package com.github.squi2rel.vp.permission;

/** 同时存在多个领地系统时，任何明确拒绝均优先。野外继续沿用 Bukkit 节点。 */
public record ClaimPermissionResolver(AreaPermissionResolver residence, AreaPermissionResolver dominion)
        implements AreaPermissionResolver {
    @Override
    public AreaPermissionDecision resolve(VideoPermissionPlayer player, VideoPermissionAction action, VideoPermissionContext context) {
        var first = residence.resolve(player, action, context);
        if (first == null || first == AreaPermissionDecision.DENY) return AreaPermissionDecision.DENY;
        var second = dominion.resolve(player, action, context);
        if (second == null || second == AreaPermissionDecision.DENY) return AreaPermissionDecision.DENY;
        return first == AreaPermissionDecision.ALLOW ? first : second;
    }

    @Override
    public AreaPermissionResolver prepare(VideoPermissionPlayer player, VideoPermissionContext context) {
        return new ClaimPermissionResolver(residence.prepare(player, context), dominion.prepare(player, context));
    }
}
