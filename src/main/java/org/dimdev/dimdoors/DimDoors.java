package org.dimdev.dimdoors;

import java.io.File;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.MinecraftForge;

import org.dimdev.dimdoors.blocks.BlockDimWall;
import org.dimdev.dimdoors.blocks.BlockDimWallPerm;
import org.dimdev.dimdoors.blocks.BlockDoorGold;
import org.dimdev.dimdoors.blocks.BlockDoorQuartz;
import org.dimdev.dimdoors.blocks.BlockFadebloom;
import org.dimdev.dimdoors.blocks.BlockGoldDimDoor;
import org.dimdev.dimdoors.blocks.BlockLimbo;
import org.dimdev.dimdoors.blocks.BlockRift;
import org.dimdev.dimdoors.blocks.BlockSolidStatic;
import org.dimdev.dimdoors.blocks.DimensionalDoor;
import org.dimdev.dimdoors.blocks.PersonalDimDoor;
import org.dimdev.dimdoors.blocks.TransTrapdoor;
import org.dimdev.dimdoors.blocks.TransientDoor;
import org.dimdev.dimdoors.blocks.UnstableDoor;
import org.dimdev.dimdoors.blocks.WarpDoor;
import org.dimdev.dimdoors.commands.CommandCreateAgedRift;
import org.dimdev.dimdoors.commands.CommandCreatePocket;
import org.dimdev.dimdoors.commands.CommandCreateRandomRift;
import org.dimdev.dimdoors.commands.CommandDeleteRifts;
import org.dimdev.dimdoors.commands.CommandExportDungeon;
import org.dimdev.dimdoors.commands.CommandListDungeons;
import org.dimdev.dimdoors.commands.CommandResetDungeons;
import org.dimdev.dimdoors.commands.CommandTeleportPlayer;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.config.DDWorldProperties;
import org.dimdev.dimdoors.core.PocketManager;
import org.dimdev.dimdoors.enchantment.EnchantmentTranscendent;
import org.dimdev.dimdoors.enchantment.EnchantmentTrepidation;
import org.dimdev.dimdoors.enchantment.Transcendent;
import org.dimdev.dimdoors.enchantment.TrepidationMobs;
import org.dimdev.dimdoors.helpers.ChunkLoaderHelper;
import org.dimdev.dimdoors.helpers.DungeonHelper;
import org.dimdev.dimdoors.items.ItemBlockDimWall;
import org.dimdev.dimdoors.items.ItemDDKey;
import org.dimdev.dimdoors.items.ItemDimRecord;
import org.dimdev.dimdoors.items.ItemDimensionalDoor;
import org.dimdev.dimdoors.items.ItemFadebloom;
import org.dimdev.dimdoors.items.ItemGoldDimDoor;
import org.dimdev.dimdoors.items.ItemGoldDoor;
import org.dimdev.dimdoors.items.ItemMaterial;
import org.dimdev.dimdoors.items.ItemPersonalDoor;
import org.dimdev.dimdoors.items.ItemQuartzDoor;
import org.dimdev.dimdoors.items.ItemRiftBlade;
import org.dimdev.dimdoors.items.ItemRiftSignature;
import org.dimdev.dimdoors.items.ItemRiftStabilizer;
import org.dimdev.dimdoors.items.ItemStabilizedRiftSignature;
import org.dimdev.dimdoors.items.ItemStableFabric;
import org.dimdev.dimdoors.items.ItemUnstableDoor;
import org.dimdev.dimdoors.items.ItemWarpDoor;
import org.dimdev.dimdoors.items.ItemWorldThread;
import org.dimdev.dimdoors.items.itemRiftRemover;
import org.dimdev.dimdoors.network.DimDoorsNetwork;
import org.dimdev.dimdoors.schematic.BlockRotator;
import org.dimdev.dimdoors.ticking.CustomLimboPopulator;
import org.dimdev.dimdoors.ticking.EntityFallingDripstone;
import org.dimdev.dimdoors.ticking.LimboArrivals;
import org.dimdev.dimdoors.ticking.LimboDecayScheduler;
import org.dimdev.dimdoors.ticking.LimboHunger;
import org.dimdev.dimdoors.ticking.MobMonolith;
import org.dimdev.dimdoors.ticking.RiftRegenerator;
import org.dimdev.dimdoors.ticking.ServerTickHandler;
import org.dimdev.dimdoors.tileentities.TileEntityDimDoor;
import org.dimdev.dimdoors.tileentities.TileEntityDimDoorGold;
import org.dimdev.dimdoors.tileentities.TileEntityRift;
import org.dimdev.dimdoors.tileentities.TileEntityTransTrapdoor;
import org.dimdev.dimdoors.world.BiomeGenLimbo;
import org.dimdev.dimdoors.world.BiomeGenPocket;
import org.dimdev.dimdoors.world.DDBiomeGenBase;
import org.dimdev.dimdoors.world.FallingDripstone;
import org.dimdev.dimdoors.world.LimboDecay;
import org.dimdev.dimdoors.world.LimboProvider;
import org.dimdev.dimdoors.world.PersonalPocketProvider;
import org.dimdev.dimdoors.world.PocketProvider;
import org.dimdev.dimdoors.world.gateways.GatewayGenerator;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

@Mod(
    modid = DimDoors.modid,
    name = "Dimensional Doors: Adventura Arcana Edition",
    version = DimDoors.version,
    guiFactory = "org.dimdev.dimdoors.client.GuiFactory")
public class DimDoors {

    public static final String version = Tags.VERSION;
    public static final String modid = "dimdoors";

    // TODO need a place to stick all these constants
    public static final int NETHER_DIMENSION_ID = -1;

    // need to clean up
    @SidedProxy(clientSide = "org.dimdev.dimdoors.client.ClientProxy", serverSide = "org.dimdev.dimdoors.CommonProxy")
    public static CommonProxy proxy;

    @Instance(DimDoors.modid)
    public static DimDoors instance;

    public static Block quartzDoor;
    public static Block personalDimDoor;
    public static Block transientDoor;
    public static Block warpDoor;
    public static Block goldenDoor;
    public static Block goldenDimensionalDoor;
    public static Block unstableDoor;
    public static Block blockLimbo;
    public static Block blockSolidStatic;
    public static Block fadebloom;
    public static DimensionalDoor dimensionalDoor;
    public static Block blockDimWall;
    public static TransTrapdoor transTrapdoor;
    public static Block blockDimWallPerm;
    public static BlockRift blockRift;

    public static Item itemGoldenDimensionalDoor;
    public static Item itemGoldenDoor;
    public static Item itemWorldThread;
    public static Enchantment transcendent;
    public static Enchantment trepidation;
    // Limbo materials, from 6.x, for other mods to use
    public static Item itemFrayedFilament;
    public static Item itemLiminalLint;
    public static Item itemInfrangibleFiber;
    public static Item itemEnduringFibers;
    public static Item itemFabricOfFinality;
    // 6.x's music discs
    public static Item itemRecordCreepy;
    public static Item itemRecordTheyStareBack;
    public static Item itemRecordWhiteVoid;

    public static Item itemRiftBlade;
    public static ItemDimensionalDoor itemDimensionalDoor;
    public static Item itemWarpDoor;
    public static Item itemRiftRemover;
    public static Item itemRiftStabilizer;
    public static Item itemRiftSignature;
    public static Item itemStableFabric;
    public static Item itemUnstableDoor;
    public static Item itemDDKey;
    public static Item itemQuartzDoor;
    public static Item itemPersonalDoor;
    public static Item itemStabilizedRiftSignature;

    public static BiomeGenBase limboBiome;
    public static BiomeGenBase pocketBiome;

    public static DDProperties properties;
    public static DDWorldProperties worldProperties;
    public static CustomLimboPopulator spawner; // Added this field temporarily. Will be refactored out later.
    public static final LimboArrivals limboArrivals = new LimboArrivals();
    public static RiftRegenerator riftRegenerator;
    public static GatewayGenerator gatewayGenerator;
    public static DeathTracker deathTracker;
    /** Set by an "arrowsCatchFire" message from a mod that lights arrows flying through fire, as modern versions do. */
    public static boolean arrowsCatchFire;
    private static ServerTickHandler serverTickHandler;
    private static LimboDecayScheduler limboDecayScheduler;
    private static LimboDecay limboDecay;
    private static EventHookContainer hooks;

    // TODO this is a temporary workaround for saving data
    private String currrentSaveRootDirectory;

    public static CreativeTabs dimDoorsCreativeTab = new CreativeTabs("dimDoorsCreativeTab") {

        @Override
        public Item getTabIconItem() {
            return DimDoors.itemDimensionalDoor;
        }
    };

    @EventHandler
    public void onPreInitialization(FMLPreInitializationEvent event) {
        // This should be the FIRST thing that gets done.
        String path = event.getSuggestedConfigurationFile()
            .getAbsolutePath()
            .replace(modid, "DimDoors");

        properties = DDProperties.initialize(new File(path));

        // Now do other stuff
        hooks = new EventHookContainer(properties);
        MinecraftForge.EVENT_BUS.register(hooks);
        MinecraftForge.TERRAIN_GEN_BUS.register(hooks);

        proxy.registerSidedHooks(properties);

        DimDoorsNetwork.init();
    }

    @EventHandler
    public void onInitialization(FMLInitializationEvent event) {
        // Initialize ServerTickHandler instance
        serverTickHandler = new ServerTickHandler();
        FMLCommonHandler.instance()
            .bus()
            .register(serverTickHandler);
        FMLCommonHandler.instance()
            .bus()
            .register(new LimboHunger(properties));
        FMLCommonHandler.instance()
            .bus()
            .register(limboArrivals);
        FMLCommonHandler.instance()
            .bus()
            .register(new PostponedLimbo(properties));

        // Initialize LimboDecay instance: required for BlockLimbo
        limboDecay = new LimboDecay(properties);

        // Initialize blocks and items
        transientDoor = new TransientDoor(Material.iron, properties).setHardness(1.0F)
            .setStepSound(Block.soundTypeMetal)
            .setBlockName("transientDoor");
        goldenDimensionalDoor = new BlockGoldDimDoor(Material.iron, properties).setHardness(1.0F)
            .setStepSound(Block.soundTypeMetal)
            .setBlockName("dimDoorGold")
            .setBlockTextureName("itemGoldDimDoor");

        quartzDoor = new BlockDoorQuartz(Material.rock).setHardness(0.1F)
            .setBlockName("doorQuartz")
            .setBlockTextureName("itemQuartzDoor");
        personalDimDoor = new PersonalDimDoor(Material.rock, properties).setHardness(0.1F)
            .setBlockName("dimDoorPersonal")
            .setBlockTextureName("itemQuartzDimDoor");

        goldenDoor = new BlockDoorGold(Material.iron).setHardness(0.1F)
            .setStepSound(Block.soundTypeMetal)
            .setBlockName("doorGold")
            .setBlockTextureName("itemGoldDoor");
        blockDimWall = new BlockDimWall(0, Material.iron).setLightLevel(1.0F)
            .setHardness(0.1F)
            .setBlockName("blockDimWall");
        blockDimWallPerm = (new BlockDimWallPerm(0, Material.iron)).setLightLevel(1.0F)
            .setBlockUnbreakable()
            .setResistance(6000000.0F)
            .setBlockName("blockDimWallPerm");
        warpDoor = new WarpDoor(Material.wood, properties).setHardness(1.0F)
            .setStepSound(Block.soundTypeWood)
            .setBlockName("dimDoorWarp")
            .setBlockTextureName("itemDimDoorWarp");
        blockLimbo = new BlockLimbo(15, Material.iron, properties.LimboDimensionID, limboDecay).setHardness(.2F)
            .setBlockName("BlockLimbo")
            .setLightLevel(.0F);
        blockSolidStatic = new BlockSolidStatic().setBlockName("blockSolidStatic");
        if (properties.FadebloomsEnabled) fadebloom = new BlockFadebloom(properties);
        unstableDoor = (new UnstableDoor(Material.iron, properties).setHardness(.2F)
            .setStepSound(Block.soundTypeMetal)
            .setBlockName("chaosDoor")
            .setLightLevel(.0F)
            .setBlockTextureName("itemChaosDoor"));
        dimensionalDoor = (DimensionalDoor) (new DimensionalDoor(Material.iron, properties).setHardness(1.0F)
            .setResistance(2000.0F)
            .setStepSound(Block.soundTypeMetal)
            .setBlockName("dimDoor")
            .setBlockTextureName("itemDimDoor"));
        transTrapdoor = (TransTrapdoor) (new TransTrapdoor(Material.wood).setHardness(1.0F)
            .setStepSound(Block.soundTypeWood)
            .setBlockName("dimHatch"));
        blockRift = (BlockRift) (new BlockRift(Material.fire, properties).setHardness(1.0F)
            .setBlockName("rift"));

        itemDDKey = (new ItemDDKey()).setUnlocalizedName("itemDDKey");
        itemQuartzDoor = (new ItemQuartzDoor(Material.rock)).setUnlocalizedName("itemQuartzDoor");
        itemPersonalDoor = (new ItemPersonalDoor(Material.rock, null)).setUnlocalizedName("itemQuartzDimDoor");
        itemGoldenDoor = (new ItemGoldDoor(Material.wood)).setUnlocalizedName("itemGoldDoor");
        itemGoldenDimensionalDoor = (new ItemGoldDimDoor(Material.iron, null)).setUnlocalizedName("itemGoldDimDoor");
        itemDimensionalDoor = (ItemDimensionalDoor) (new ItemDimensionalDoor(Material.iron, null))
            .setUnlocalizedName("itemDimDoor");
        itemWarpDoor = (new ItemWarpDoor(Material.wood, null)).setUnlocalizedName("itemDimDoorWarp");
        itemRiftSignature = (new ItemRiftSignature()).setUnlocalizedName("itemLinkSignature");
        itemRiftRemover = (new itemRiftRemover(Material.wood)).setUnlocalizedName("itemRiftRemover");
        itemRiftStabilizer = (new ItemRiftStabilizer()).setUnlocalizedName("itemRiftStabilizer");
        itemStableFabric = (new ItemStableFabric(0)).setUnlocalizedName("itemStableFabric");
        itemUnstableDoor = (new ItemUnstableDoor(Material.iron, null)).setUnlocalizedName("itemChaosDoor");
        itemRiftBlade = (new ItemRiftBlade(properties)).setUnlocalizedName("ItemRiftBlade");
        itemStabilizedRiftSignature = (new ItemStabilizedRiftSignature()).setUnlocalizedName("itemStabilizedRiftSig");
        itemWorldThread = (new ItemWorldThread()).setUnlocalizedName("itemWorldThread");
        itemFrayedFilament = new ItemMaterial().setUnlocalizedName("itemFrayedFilament");
        itemLiminalLint = new ItemMaterial().setUnlocalizedName("itemLiminalLint");
        itemInfrangibleFiber = new ItemMaterial().setUnlocalizedName("itemInfrangibleFiber");
        itemEnduringFibers = new ItemMaterial().setUnlocalizedName("itemEnduringFibers");
        itemFabricOfFinality = new ItemMaterial().setUnlocalizedName("itemFabricOfFinality");
        itemRecordCreepy = new ItemDimRecord("creepy");
        itemRecordTheyStareBack = new ItemDimRecord("they_stare_back");
        itemRecordWhiteVoid = new ItemDimRecord("white_void");

        // Check if other biomes have been registered with the same IDs we want. If so, crash Minecraft
        // to notify the user instead of letting it pass and conflicting with Biomes o' Plenty.
        DDBiomeGenBase.checkBiomes(new int[] { properties.LimboBiomeID, properties.PocketBiomeID });

        // Initialize our biomes
        DimDoors.limboBiome = (new BiomeGenLimbo(properties.LimboBiomeID));
        DimDoors.pocketBiome = (new BiomeGenPocket(properties.PocketBiomeID));

        GameRegistry.registerBlock(quartzDoor, null, "Quartz Door");
        GameRegistry.registerBlock(personalDimDoor, null, "Personal Dimensional Door");
        GameRegistry.registerBlock(goldenDoor, null, "Golden Door");
        GameRegistry.registerBlock(goldenDimensionalDoor, null, "Golden Dimensional Door");
        GameRegistry.registerBlock(unstableDoor, null, "Unstable Door");
        GameRegistry.registerBlock(warpDoor, null, "Warp Door");
        GameRegistry.registerBlock(blockRift, "Rift");
        GameRegistry.registerBlock(blockLimbo, "Unraveled Fabric");
        GameRegistry.registerBlock(blockSolidStatic, "Solid Static");
        if (fadebloom != null) GameRegistry.registerBlock(fadebloom, ItemFadebloom.class, "fadebloom");
        GameRegistry.registerBlock(dimensionalDoor, null, "Dimensional Door");
        GameRegistry.registerBlock(transTrapdoor, "Transdimensional Trapdoor");
        GameRegistry.registerBlock(blockDimWallPerm, "Fabric of RealityPerm");
        GameRegistry.registerBlock(transientDoor, "transientDoor");
        GameRegistry.registerItem(itemDDKey, "Rift Key");
        GameRegistry.registerItem(itemQuartzDoor, "Quartz Door Item");
        GameRegistry.registerItem(itemPersonalDoor, "Personal Dimensional Door Item");
        GameRegistry.registerItem(itemGoldenDoor, "Golden Door Item");
        GameRegistry.registerItem(itemGoldenDimensionalDoor, "Golden Dimensional Door Item");
        GameRegistry.registerItem(itemDimensionalDoor, "Dimensional Door Item");
        GameRegistry.registerItem(itemWarpDoor, "Warp Door Item");
        GameRegistry.registerItem(itemRiftSignature, "Rift Signature");
        GameRegistry.registerItem(itemRiftRemover, "Rift Remover");
        GameRegistry.registerItem(itemRiftStabilizer, "Rift Stabilizer");
        GameRegistry.registerItem(itemStableFabric, "Stable Fabric Item");
        GameRegistry.registerItem(itemUnstableDoor, "Unstable Door Item");
        GameRegistry.registerItem(itemRiftBlade, "Rift Blade");
        GameRegistry.registerItem(itemStabilizedRiftSignature, "Stabilized Rift Signature");
        GameRegistry.registerItem(itemWorldThread, "World Thread");
        GameRegistry.registerItem(itemFrayedFilament, "Frayed Filament");
        GameRegistry.registerItem(itemLiminalLint, "Liminal Lint");
        GameRegistry.registerItem(itemInfrangibleFiber, "Infrangible Fiber");
        GameRegistry.registerItem(itemEnduringFibers, "Enduring Fibers");
        GameRegistry.registerItem(itemFabricOfFinality, "Fabric of Finality");
        GameRegistry.registerItem(itemRecordCreepy, "Music Disc Creepy");
        GameRegistry.registerItem(itemRecordTheyStareBack, "Music Disc They Stare Back");
        GameRegistry.registerItem(itemRecordWhiteVoid, "Music Disc White Void");

        GameRegistry.registerBlock(blockDimWall, ItemBlockDimWall.class, "Fabric of Reality");

        // Dimensional variants of other doors, from the door variant list
        DoorVariants.register(properties);
        TrapdoorVariants.register(properties);

        BlockRotator.setupOrientations();

        if (!DimensionManager.registerProviderType(properties.PocketProviderID, PocketProvider.class, false))
            throw new IllegalStateException(
                "There is a provider ID conflict between PocketProvider from Dimensional Doors and another provider type. Fix your configuration!");
        if (!DimensionManager.registerProviderType(properties.LimboProviderID, LimboProvider.class, false))
            throw new IllegalStateException(
                "There is a provider ID conflict between LimboProvider from Dimensional Doors and another provider type. Fix your configuration!");
        if (!DimensionManager
            .registerProviderType(properties.PersonalPocketProviderID, PersonalPocketProvider.class, false))
            throw new IllegalStateException(
                "There is a provider ID conflict between PersonalPocketProvider from Dimensional Doors and another provider type. Fix your configuration!");

        DimensionManager.registerDimension(properties.LimboDimensionID, properties.LimboProviderID);
        // The shared pocket dimensions; pockets and dungeons are drawn alike, personal pockets bright
        DimensionManager.registerDimension(properties.PublicPocketDimensionID, properties.PocketProviderID);
        DimensionManager.registerDimension(properties.DungeonPocketDimensionID, properties.PocketProviderID);
        DimensionManager.registerDimension(properties.PersonalPocketDimensionID, properties.PersonalPocketProviderID);

        GameRegistry.registerTileEntity(TileEntityDimDoor.class, "TileEntityDimDoor");
        GameRegistry.registerTileEntity(TileEntityRift.class, "TileEntityRift");
        GameRegistry.registerTileEntity(TileEntityTransTrapdoor.class, "TileEntityDimHatch");
        GameRegistry.registerTileEntity(TileEntityDimDoorGold.class, "TileEntityDimDoorGold");

        EntityRegistry.registerModEntity(MobMonolith.class, "Monolith", properties.MonolithEntityID, this, 70, 1, true);
        EntityRegistry.registerModEntity(
            EntityFallingDripstone.class,
            "FallingDripstone",
            properties.FallingDripstoneEntityID,
            this,
            160,
            20,
            true);
        MinecraftForge.EVENT_BUS.register(new FallingDripstone());
        EntityList.IDtoClassMapping.put(properties.MonolithEntityID, MobMonolith.class);
        EntityList.entityEggs
            .put(properties.MonolithEntityID, new EntityList.EntityEggInfo(properties.MonolithEntityID, 0, 0xffffff));

        int id = properties.TranscendentEnchantmentID;
        transcendent = freeEnchantmentID(id, "Transcendent") ? new EnchantmentTranscendent(id) : null;
        id = properties.TrepidationEnchantmentID;
        trepidation = freeEnchantmentID(id, "Trepidation") ? new EnchantmentTrepidation(id) : null;
        TrepidationMobs.configure(properties.TrepidationMobs);
        MinecraftForge.EVENT_BUS.register(new Transcendent());

        CraftingManager.registerRecipes(properties);
        CraftingManager.registerDispenserBehaviors();
        FMLCommonHandler.instance()
            .bus()
            .register(new CraftingManager());

        DungeonHelper.initialize();
        gatewayGenerator = new GatewayGenerator(properties);
        GameRegistry.registerWorldGenerator(DimDoors.gatewayGenerator, 0);
        FMLCommonHandler.instance()
            .bus()
            .register(gatewayGenerator);

        // Register loot chests
        DDLoot.registerInfo(properties);
        proxy.loadTextures();
        proxy.registerRenderers();
        FMLCommonHandler.instance()
            .bus()
            .register(new ConnectionHandler());
    }

    public static void translateAndAdd(String key, List list) {
        for (int i = 0; i < 10; i++) {
            if (StatCollector.canTranslate(key + i)) {
                String line = StatCollector.translateToLocal(key + i);
                list.add(line);
            } else break;
        }
    }

    /** Whether an enchantment can take this ID, saying why not if it can't. -1 turns it off. */
    private static boolean freeEnchantmentID(int id, String name) {
        if (id < 0) return false;
        Enchantment[] list = Enchantment.enchantmentsList;
        if (id < list.length && list[id] == null) return true;
        System.err.println(
            "Dimensional Doors leaves " + name
                + " out: enchantment ID "
                + id
                + (id < list.length ? " is taken by " + list[id].getName() : " is out of range"));
        return false;
    }

    @EventHandler
    public void onMessages(FMLInterModComms.IMCEvent event) {
        for (FMLInterModComms.IMCMessage message : event.getMessages()) {
            if (message.key.equals("arrowsCatchFire")) arrowsCatchFire = true;
        }
    }

    @EventHandler
    public void onPostInitialization(FMLPostInitializationEvent event) {
        // Check in case other mods have registered over our biome IDs
        DDBiomeGenBase.checkBiomes(new int[] { properties.LimboBiomeID, properties.PocketBiomeID });

        ForgeChunkManager.setForcedChunkLoadingCallback(instance, new ChunkLoaderHelper());
    }

    @EventHandler
    public void onServerStopped(FMLServerStoppedEvent event) {
        try {
            PocketManager.tryUnload();
            if (deathTracker != null) {
                deathTracker.writeToFile();
                deathTracker = null;
            }
            worldProperties = null;
            currrentSaveRootDirectory = null;

            // Unregister all tick receivers from serverTickHandler to avoid leaking
            // scheduled tasks between single-player game sessions
            if (serverTickHandler != null) serverTickHandler.unregisterReceivers();
            spawner = null;
            riftRegenerator = null;
            limboDecayScheduler = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @EventHandler
    public void onServerAboutToStart(FMLServerAboutToStartEvent event) {
        currrentSaveRootDirectory = DimensionManager.getCurrentSaveRootDirectory()
            .getAbsolutePath();

        // Load the config file that's specific to this world
        worldProperties = new DDWorldProperties(
            new File(currrentSaveRootDirectory + "/DimensionalDoors/DimDoorsWorld.cfg"));

        // Initialize a new DeathTracker
        deathTracker = new DeathTracker(currrentSaveRootDirectory + "/DimensionalDoors/data/deaths.txt");

        // Register regular tick receivers
        // CustomLimboPopulator should be initialized before any provider instances are created
        spawner = new CustomLimboPopulator(serverTickHandler, properties);
        riftRegenerator = new RiftRegenerator(serverTickHandler, blockRift);
        limboDecayScheduler = new LimboDecayScheduler(serverTickHandler, limboDecay);

        hooks.setSessionFields(worldProperties, riftRegenerator);
    }

    @EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        // Register commands with the server
        event.registerServerCommand(CommandResetDungeons.instance());
        // CommandCreateAgedRift answers /dd-rift for both
        event.registerServerCommand(CommandListDungeons.instance());
        event.registerServerCommand(CommandCreateRandomRift.instance());
        event.registerServerCommand(CommandDeleteRifts.instance());
        event.registerServerCommand(CommandExportDungeon.instance());
        event.registerServerCommand(CommandCreatePocket.instance());
        event.registerServerCommand(CommandCreateAgedRift.instance());
        event.registerServerCommand(CommandTeleportPlayer.instance());

        try {
            ChunkLoaderHelper.loadForcedChunkWorlds(event);
        } catch (Exception e) {
            System.err.println("Failed to load chunk loaders for Dimensional Doors. The following error occurred:");
            System.err.println(e);
        }
    }

    public String getCurrentSavePath() {
        return this.currrentSaveRootDirectory;
    }

    public static void sendChat(EntityPlayer player, String message) {
        ChatComponentText text = new ChatComponentText(message);
        player.addChatComponentMessage(text);
    }
}
