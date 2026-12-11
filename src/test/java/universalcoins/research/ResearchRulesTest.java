package universalcoins.research;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;
import universalcoins.research.ResearchNetwork.Action;
import universalcoins.research.ResearchNetwork.Request;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchPlayerData.Award;
import universalcoins.research.ResearchPlayerData.Progress;

public class ResearchRulesTest {
    private final ResearchOdds odds = new ResearchOdds(50, 1395, 60, 10);

    @Test
    public void baseRateBoundariesAreExclusive() {
        assertEquals(Rank.S, odds.roll(49, 0, 0));
        assertEquals(Rank.A, odds.roll(50, 0, 0));
        assertEquals(Rank.A, odds.roll(1444, 0, 0));
        assertEquals(Rank.B, odds.roll(1445, 0, 0));
    }

    @Test
    public void guaranteesTriggerOnTheTenthAndSixtiethPulls() {
        assertEquals(Rank.B, odds.roll(9999, 58, 8));
        assertEquals(Rank.A, odds.roll(9999, 58, 9));
        assertEquals(Rank.S, odds.roll(9999, 59, 9));
    }

    @Test
    public void batchResetsPityAtTheCorrectPull() {
        Progress progress = new Progress(57, 8);
        for (int i = 0; i < 10; i++) {
            Rank rank = odds.roll(9999, progress.sinceS, progress.sinceA);
            assertEquals(i == 2 ? Rank.S : i == 1 ? Rank.A : Rank.B, rank);
            progress.advance(rank);
        }
        assertEquals(7, progress.sinceS);
        assertEquals(7, progress.sinceA);
    }

    @Test
    public void naturalSResetsBothCounters() {
        Progress progress = new Progress(30, 4);
        progress.advance(odds.roll(12, progress.sinceS, progress.sinceA));
        assertEquals(0, progress.sinceS);
        assertEquals(0, progress.sinceA);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidRateCannotCreateABanner() {
        new ResearchOdds(9_000, 1_000, 60, 10);
    }

    @Test
    public void upgradeAddsRelicDefaultsAndKeepsCustomBannerSettings() throws Exception {
        JsonObject config = new JsonParser().parse("{\"banners\":{\"builder\":{\"coins\":3100},"
                + "\"weapons\":{\"coins\":1234}}}").getAsJsonObject();
        assertTrue(ResearchConfig.addRelicsToLegacyConfig(config));
        JsonObject banners = config.getAsJsonObject("banners");
        JsonObject relics = banners.getAsJsonObject(ResearchBanner.RELICS.id);
        assertEquals(5000, relics.get("coins").getAsInt());
        assertEquals(1234, banners.getAsJsonObject("weapons").get("coins").getAsInt());
        assertEquals(3100, banners.getAsJsonObject("builder").get("coins").getAsInt());
        relics.addProperty("coins", 1800);
        assertFalse(ResearchConfig.addRelicsToLegacyConfig(config));
        assertTrue(ResearchConfig.upgradePriceDefaults(config));
        assertEquals(1800, banners.getAsJsonObject("relics").get("coins").getAsInt());
        assertEquals(1234, banners.getAsJsonObject("weapons").get("coins").getAsInt());
    }

    @Test
    public void upgradeRepricesOldDefaultsOnlyOnce() {
        JsonObject config = new JsonParser().parse("{\"banners\":{\"weapons\":{\"coins\":1500},"
                + "\"modded\":{\"coins\":4000},\"relics\":{\"coins\":2000},\"expedition\":{\"coins\":2750},"
                + "\"abilities\":{\"coins\":5000},\"rocketry\":{\"coins\":4000}}}").getAsJsonObject();
        assertTrue(ResearchConfig.upgradePriceDefaults(config));
        JsonObject banners = config.getAsJsonObject("banners");
        assertEquals(3000, banners.getAsJsonObject("weapons").get("coins").getAsInt());
        assertEquals(5000, banners.getAsJsonObject("modded").get("coins").getAsInt());
        assertEquals(5000, banners.getAsJsonObject("relics").get("coins").getAsInt());
        assertEquals(4000, banners.getAsJsonObject("expedition").get("coins").getAsInt());
        assertEquals(5000, banners.getAsJsonObject("abilities").get("coins").getAsInt());
        assertEquals(4000, banners.getAsJsonObject("rocketry").get("coins").getAsInt());

        banners.getAsJsonObject("weapons").addProperty("coins", 1500);
        assertFalse(ResearchConfig.upgradePriceDefaults(config));
        assertEquals(1500, banners.getAsJsonObject("weapons").get("coins").getAsInt());
    }

    @Test
    public void oldBuilderAwardsKeepTheirLabelAndPityCarriesToRelics() {
        NBTTagCompound history = new NBTTagCompound();
        history.setString("banner", "builder");
        history.setString("rank", "A");
        history.setInteger("cost", 2250);
        Award award = Award.fromNBT(history);
        assertEquals(ResearchBanner.LEGACY_BUILDER, award.banner);
        assertEquals(2250, award.cost);
        assertEquals("builder", ResearchBanner.RELICS.progressKey());
    }

    @Test
    public void pullRequestRoundTripsAndRejectsTruncation() {
        ByteBuf buffer = Unpooled.buffer();
        try {
            Request sent = new Request(100, 98643L, 12, Action.PULL, ResearchBanner.MODDED, 10, 0, true);
            sent.toBytes(buffer);

            Request bad = new Request();
            bad.fromBytes(buffer.slice(0, buffer.readableBytes() - 1));
            assertNull(bad.action);

            Request decoded = new Request();
            decoded.fromBytes(buffer);
            assertEquals(Action.PULL, decoded.action);
            assertEquals(ResearchBanner.MODDED, decoded.banner);
            assertEquals(10, decoded.value);
            assertEquals(12, decoded.sequence);
            assertEquals(98643L, decoded.session);
            assertEquals(100, decoded.windowId);
            assertEquals(true, decoded.useCard);
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
