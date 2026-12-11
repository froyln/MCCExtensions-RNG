package dev.mccextensions.rng;

import dev.mccextensions.api.Extension;
import dev.mccextensions.api.ExtensionContext;
import dev.mccextensions.api.RuleSnapshot;
import dev.mccextensions.api.capability.RngManipulationCapability;
import dev.mccextensions.api.command.CommandCompletions;
import dev.mccextensions.api.command.CommandSpec;
import dev.mccextensions.api.rule.RuleCategoryTag;
import dev.mccextensions.api.rule.RuleDefinition;
import dev.mccextensions.api.rule.RuleHandle;

import java.util.Collections;

public final class RngExtension implements Extension {
    private RngManipulationCapability rng;
    private RuleHandle<Boolean> commandRng;
    private RuleHandle<Boolean> netherRng;
    private RuleHandle<Boolean> endRng;

    @Override
    public void onInitialize(ExtensionContext ctx) {
        this.rng = ctx.capabilities().get(RngManipulationCapability.class)
                .orElseThrow(() -> new IllegalStateException(
                        "RngExtension requires features.builtIn.rng: \"delegated\" in mccextensions/config.yml"));

        this.commandRng = ctx.rules().register(RuleDefinition.bool("commandRNG", true)
                .desc("Enables delegated /rng command to query and manipulate world RNG")
                .categories(RuleCategoryTag.COMMANDS)
                .tags("rng")
                .build());

        this.netherRng = ctx.rules().register(RuleDefinition.bool("netherRNG", false)
                .desc("Turning nether RNG manipulation on or off (delegated extension)")
                .categories(RuleCategoryTag.CREATIVE)
                .tags("rng")
                .build());
        this.netherRng.onChange((c, o, n) -> rng.setNetherStructureRngEnabled(n));

        this.endRng = ctx.rules().register(RuleDefinition.bool("endRNG", false)
                .desc("Turning end RNG manipulation on or off (delegated extension)")
                .categories(RuleCategoryTag.CREATIVE)
                .tags("rng")
                .build());
        this.endRng.onChange((c, o, n) -> rng.setEndStructureRngEnabled(n));

        ctx.commands().register(CommandSpec.builder("rng")
                .usage("/rng <status|setSeed <seed>|getLCG|setLCG <dim> <val>|setEndChunkSeed <seed> [once]>")
                .permissionRule("commandRNG")
                .completer(c -> {
                    if (c.args().length <= 1) {
                        String p = c.args().length == 0 ? "" : c.args()[0];
                        return CommandCompletions.matchingPrefix(p, "status", "setSeed", "getLCG", "setLCG", "setEndChunkSeed");
                    }
                    if (c.args().length == 2 && "setLCG".equalsIgnoreCase(c.args()[0])) {
                        return CommandCompletions.matchingPrefix(c.args()[1], "OVERWORLD", "NETHER", "THE_END");
                    }
                    if (c.args().length == 3 && "setEndChunkSeed".equalsIgnoreCase(c.args()[0])) {
                        return CommandCompletions.matchingPrefix(c.args()[2], "once");
                    }
                    return Collections.emptyList();
                })
                .executor(c -> {
                    if (c.args().length == 0 || "status".equalsIgnoreCase(c.args()[0])) {
                        c.sender().sendMessage("[RNG-Ext] setSeed=" + rng.getWorldSeedOverride()
                                + ", endChunkSeed=" + rng.getEndChunkSeedOverride()
                                + ", netherRNG=" + netherRng.get()
                                + ", endRNG=" + endRng.get());
                        return;
                    }
                    String sub = c.args()[0];
                    if ("setSeed".equalsIgnoreCase(sub) && c.args().length >= 2) {
                        long seed = Long.parseLong(c.args()[1]);
                        rng.setWorldSeedOverride(seed);
                        c.sender().sendMessage("[RNG-Ext] RNG seed set to " + seed);
                    } else if ("getLCG".equalsIgnoreCase(sub)) {
                        c.sender().sendMessage("[RNG-Ext] OVERWORLD=" + rng.getWorldLcg(0)
                                + " NETHER=" + rng.getWorldLcg(-1)
                                + " THE_END=" + rng.getWorldLcg(1));
                    } else if ("setLCG".equalsIgnoreCase(sub) && c.args().length >= 3) {
                        int dim = parseDim(c.args()[1]);
                        int val = Integer.parseInt(c.args()[2]);
                        rng.setWorldLcg(dim, val);
                        c.sender().sendMessage("[RNG-Ext] " + c.args()[1] + " LCG changed to " + val);
                    } else if ("setEndChunkSeed".equalsIgnoreCase(sub) && c.args().length >= 2) {
                        long seed = Long.parseLong(c.args()[1]);
                        if (c.args().length >= 3 && "once".equalsIgnoreCase(c.args()[2])) {
                            rng.setEndChunkSeedOnce(seed);
                            c.sender().sendMessage("[RNG-Ext] Set End chunk seed once to " + seed);
                        } else {
                            rng.setEndChunkSeedOverride(seed);
                            c.sender().sendMessage("[RNG-Ext] Set End chunk seed to " + seed);
                        }
                    } else {
                        c.sender().sendMessage("Usage: /rng <status|setSeed <seed>|getLCG|setLCG <dim> <val>|setEndChunkSeed <seed> [once]>");
                    }
                })
                .build());
    }

    @Override
    public void onRulesApplied(RuleSnapshot snapshot) {
        rng.setNetherStructureRngEnabled(netherRng.get());
        rng.setEndStructureRngEnabled(endRng.get());
    }

    private static int parseDim(String name) {
        if ("NETHER".equalsIgnoreCase(name) || "-1".equals(name)) return -1;
        if ("THE_END".equalsIgnoreCase(name) || "END".equalsIgnoreCase(name) || "1".equals(name)) return 1;
        return 0;
    }
}
