package com.mathmod.acquisition;

import com.mathmod.MathMod;
import com.mathmod.manuscript.ManuscriptDefinitions;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModVillagers;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.SmallRuins;
import com.mathmod.worldgen.RuinSearch;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The map that a Mathemagician sells: to the nearest ruin of the tradition of the land that the villager comes from. No other
 * map leads there. A villager looks for it once, over many ticks,
 * and sells nothing when there is no ruin in reach.
 */
public final class RuinMaps {
    /** Marks the offer, so that it is never made twice. */
    static final String OFFER = MathMod.MOD_ID + ":ruin_map";
    /** What a villager remembers: how far it looked without finding a ruin, in blocks. */
    static final String SEARCHED = MathMod.MOD_ID + ":ruin_map_searched";
    private static final byte SCALE = 2;
    private static final float DISCOUNT = 0.2F;

    private static final int PIXELS = MapItem.IMAGE_WIDTH;

    /** The search of the moment, whose it is, and how far it goes. */
    private static RuinSearch search;
    private static UUID looking;
    private static int blocks;
    private static ItemStack map = ItemStack.EMPTY;
    private static CompletableFuture<boolean[]> outline;

    private RuinMaps() {
    }

    /** The ruins that a villager of this land knows of. Lands without a tradition know of all of them. */
    static List<Ruin> known(VillagerType land) {
        return land == VillagerType.PLAINS ? List.of(Ruin.CORRESPONDENCE)
                : land == VillagerType.SAVANNA ? List.of(Ruin.CHOIR)
                : land == VillagerType.DESERT ? List.of(Ruin.GNOMON, Ruin.TRIANGULATION)
                : land == VillagerType.TAIGA ? List.of(Ruin.LATHE, Ruin.TRIANGULATION)
                : land == VillagerType.SNOW ? List.of(Ruin.NETWORK)
                : List.of(Ruin.values());
    }

    static boolean sells(Villager villager) {
        return villager.getOffers().stream().anyMatch(RuinMaps::is);
    }

    static boolean is(MerchantOffer offer) {
        return OFFER.equals(offer.getResult().get(ModDataComponents.MATHEMAGICIAN_TRADE.get()));
    }

    private static boolean deals(Villager villager) {
        return villager.getVillagerData().getProfession() == ModVillagers.MATHEMAGICIAN.get()
                && villager.getVillagerData().getLevel() >= RuinMapSettings.current().villagerLevel()
                && ManuscriptDefinitions.acquisitionConfig().effectiveTradesEnabled();
    }

    /** True for a villager that still has to look for a ruin. */
    static boolean looks(Villager villager) {
        return deals(villager) && known(villager.getVillagerData().getType()).stream().anyMatch(SmallRuins::generates) && villager.getPersistentData().getInt(SEARCHED) < RuinMapSettings.current().searchBlocks() && !sells(villager);
    }

    /** One villager at a time looks for a ruin, and the others wait for their turn. */
    static boolean busy() {
        return search != null;
    }

    static void look(Villager villager) {
        looking = villager.getUUID();
        blocks = RuinMapSettings.current().searchBlocks();
        search = new RuinSearch((ServerLevel) villager.level(), villager.blockPosition(), known(villager.getVillagerData().getType()), blocks);
    }

    /** Goes on with the search, then with the drawing of the map, and offers it in the end. */
    static void tick() {
        if (search == null) {
            return;
        }
        ServerLevel level = search.level();
        if (!(level.getEntity(looking) instanceof Villager villager) || !villager.isAlive() || !looks(villager)) {
            forget();
            return;
        }
        if (!search.tick()) {
            return;
        }
        if (search.found().isEmpty()) {
            villager.getPersistentData().putInt(SEARCHED, blocks);
            forget();
            return;
        }
        RuinSearch.Found ruin = search.found().get();
        if (outline == null) {
            map = map(level, ruin.origin(), ruin.ruin());
            outline = outline(level, map);
        }
        // Nobody's list of offers changes while they read it.
        if (outline.isDone() && villager.getTradingPlayer() == null) {
            if (RuinSearch.reserve(level, ruin)) {
                if (!outline.isCompletedExceptionally()) {
                    draw(level, map, outline.join());
                }
                RuinMapSettings settings = RuinMapSettings.current();
                villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, settings.emeralds()), Optional.of(new ItemCost(Items.COMPASS)),
                        map, settings.maxUses(), settings.villagerXp(), DISCOUNT));
            }
            forget();
        }
    }

    /** Ends the search without a result. The villager starts again on another day. */
    static void forget() {
        if (search != null) {
            search.stop();
        }
        search = null;
        looking = null;
        outline = null;
        map = ItemStack.EMPTY;
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        forget();
    }

    static ItemStack map(ServerLevel level, BlockPos ruin, Ruin kind) {
        ItemStack map = MapItem.create(level, ruin.getX(), ruin.getZ(), SCALE, true, true);
        MapItemSavedData.addTargetDecoration(map, ruin, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.mathmod.ruin_map." + kind.getSerializedName()));
        map.set(ModDataComponents.MATHEMAGICIAN_TRADE.get(), OFFER);
        return map;
    }

    /** Where there is water, for each pixel of the map. Worked out in the background, because it asks for 16 thousand biomes. */
    static CompletableFuture<boolean[]> outline(ServerLevel level, ItemStack map) {
        MapItemSavedData data = MapItem.getSavedData(map, level);
        int pixel = 1 << data.scale;
        int west = data.centerX - PIXELS / 2 * pixel;
        int north = data.centerZ - PIXELS / 2 * pixel;
        int height = QuartPos.fromBlock(level.getSeaLevel());
        BiomeSource biomes = level.getChunkSource().getGenerator().getBiomeSource();
        Climate.Sampler climate = level.getChunkSource().randomState().sampler();
        return CompletableFuture.supplyAsync(() -> {
            boolean[] water = new boolean[PIXELS * PIXELS];
            for (int z = 0; z < PIXELS; z++) {
                for (int x = 0; x < PIXELS; x++) {
                    water[z * PIXELS + x] = biomes.getNoiseBiome(QuartPos.fromBlock(west + x * pixel), height, QuartPos.fromBlock(north + z * pixel), climate)
                            .is(BiomeTags.WATER_ON_MAP_OUTLINES);
                }
            }
            return water;
        }, Util.backgroundExecutor());
    }

    /** Shores as a dark line and water as thin rows. Land stays blank until somebody walks there with the map. */
    static void draw(ServerLevel level, ItemStack map, boolean[] water) {
        MapItemSavedData data = MapItem.getSavedData(map, level);
        for (int z = 1; z < PIXELS - 1; z++) {
            for (int x = 1; x < PIXELS - 1; x++) {
                int at = z * PIXELS + x;
                if (!water[at]) {
                    continue;
                }
                boolean shore = !water[at - 1] || !water[at + 1] || !water[at - PIXELS] || !water[at + PIXELS];
                if (shore || z % 4 == 0) {
                    data.setColor(x, z, shore ? MapColor.COLOR_BROWN.getPackedId(MapColor.Brightness.NORMAL) : MapColor.COLOR_ORANGE.getPackedId(MapColor.Brightness.LOW));
                }
            }
        }
    }

    /** Says why there is no map, to whoever talks to a villager that looked for a ruin in vain. */
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getTarget() instanceof Villager villager
                && !event.getEntity().isSecondaryUseActive() && deals(villager) && villager.getPersistentData().contains(SEARCHED) && !sells(villager)) {
            event.getEntity().sendSystemMessage(Component.translatable("entity.mathmod.mathemagician.no_ruin", villager.getPersistentData().getInt(SEARCHED)));
        }
    }
}
