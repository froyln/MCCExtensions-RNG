package dev.mccextensions.rng;

import dev.mccextensions.api.ExtensionMetadata;
import dev.mccextensions.api.capability.RngManipulationCapability;
import dev.mccextensions.testkit.MockServerHarness;
import dev.mccextensions.testkit.TestCommandSender;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class RngExtensionTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void controlsDelegatedRngCapabilityViaRulesAndCommand() throws Exception {
        final long[] seedOverride = {0L};
        final boolean[] netherFlag = {false};
        final boolean[] endFlag = {false};
        final int[] lcg = {12345};

        RngManipulationCapability mockRng = new RngManipulationCapability() {
            @Override public long getWorldRandSeed(int dim) { return seedOverride[0]; }
            @Override public long getWorldSeedOverride() { return seedOverride[0]; }
            @Override public void setWorldSeedOverride(long s) { seedOverride[0] = s; }
            @Override public int getWorldLcg(int dim) { return lcg[0]; }
            @Override public void setWorldLcg(int dim, int v) { lcg[0] = v; }
            @Override public long getEndChunkSeedOverride() { return 0; }
            @Override public void setEndChunkSeedOverride(long s) {}
            @Override public void setEndChunkSeedOnce(long s) {}
            @Override public boolean isNetherStructureRngEnabled() { return netherFlag[0]; }
            @Override public void setNetherStructureRngEnabled(boolean e) { netherFlag[0] = e; }
            @Override public boolean isEndStructureRngEnabled() { return endFlag[0]; }
            @Override public void setEndStructureRngEnabled(boolean e) { endFlag[0] = e; }
        };

        MockServerHarness harness = new MockServerHarness(tmp.newFolder().toPath())
                .registerCapability("rng.manipulation", RngManipulationCapability.class, mockRng);
        harness.putSavedCarpetConf("netherRNG", "true");

        ExtensionMetadata meta = ExtensionMetadata.parse("{"
                + "\"schemaVersion\":1,\"id\":\"rng\",\"name\":\"RNG\",\"version\":\"1.0.0\","
                + "\"javaVersion\":8,\"entrypoint\":\"dev.mccextensions.rng.RngExtension\",\"apiVersion\":\"^1.0.0\"}");
        harness.loadExtension(new RngExtension(), meta);

        assertTrue(netherFlag[0]);
        TestCommandSender sender = TestCommandSender.console();
        harness.executeCommand(sender, "/rng setSeed 4242");
        assertEquals(4242L, seedOverride[0]);
        harness.executeCommand(sender, "/rng status");
        assertTrue(sender.plainMessages().get(1).contains("setSeed=4242"));
    }
}
