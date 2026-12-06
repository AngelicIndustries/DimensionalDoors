package org.dimdev.dimdoors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.config.DDWorldProperties;
import org.dimdev.dimdoors.config.DoorKind;
import org.dimdev.dimdoors.core.DDTeleporter;
import org.dimdev.dimdoors.core.DimLink;
import org.dimdev.dimdoors.core.DimensionType;
import org.dimdev.dimdoors.core.NewDimData;
import org.dimdev.dimdoors.core.PocketManager;
import org.dimdev.dimdoors.items.BaseItemDoor;
import org.dimdev.dimdoors.items.ItemDoorVariant;
import org.dimdev.dimdoors.items.ItemWarpDoor;
import org.dimdev.dimdoors.ticking.RiftRegenerator;
import org.dimdev.dimdoors.util.Point4D;
import org.dimdev.dimdoors.world.LimboProvider;
import org.dimdev.dimdoors.world.PocketProvider;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class EventHookContainer {

    private static final int MAX_FOOD_LEVEL = 20;

    private final DDProperties properties;
    private DDWorldProperties worldProperties;
    private RiftRegenerator regenerator;

    public EventHookContainer(DDProperties properties) {
        this.properties = properties;
    }

    public void setSessionFields(DDWorldProperties worldProperties, RiftRegenerator regenerator) {
        // SenseiKiwi:
        // Why have a setter rather than accessing mod_pocketDim directly?
        // I want to make this dependency explicit in our code.
        this.worldProperties = worldProperties;
        this.regenerator = regenerator;
    }

    @SubscribeEvent
    public void onPlayerEvent(PlayerInteractEvent event) {
        // Handle all door placement here
        if (event.action == Action.LEFT_CLICK_BLOCK) {
            return;
        }
        World world = event.entity.worldObj;
        ItemStack stack = event.entityPlayer.inventory.getCurrentItem();
        if (stack != null) {
            if (stack.getItem() instanceof ItemWarpDoor || stack.getItem() instanceof ItemDoorVariant
                && ((ItemDoorVariant) stack.getItem()).kind() == DoorKind.WARP) {
                NewDimData data = PocketManager.getDimensionData(world);

                if (data.type() == DimensionType.PERSONAL) {
                    DimDoors.sendChat(event.entityPlayer, ("Something prevents the Warp Door from tunneling out here"));
                    // Only one side gets here: a click the client cancels never reaches the server
                    event.entityPlayer.playSound(DimDoors.modid + ":rift.refused", 1.0F, 1.0F);
                    event.setCanceled(true);
                    return;
                }
            }
            if (BaseItemDoor.tryToPlaceDoor(stack, event.entityPlayer, world, event.x, event.y, event.z, event.face)) {
                // Cancel the event so that we don't get two doors from vanilla doors
                event.setCanceled(true);
            }
        }

    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        // We need to initialize PocketManager here because onServerAboutToStart
        // fires before we can use DimensionManager and onServerStarting fires
        // after the game tries to generate terrain. If a gateway tries to
        // generate before PocketManager has initialized, we get a crash.
        if (!event.world.isRemote && !PocketManager.isLoaded()) {
            PocketManager.load();
        }
    }

    @SubscribeEvent
    public void onPlayerFall(LivingFallEvent event) {
        event.setCanceled(event.entity.worldObj.provider.dimensionId == properties.LimboDimensionID);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public boolean onDeathWithHighPriority(LivingDeathEvent event) {
        // Teleport the entity to Limbo if it's a player in a pocket dimension
        // and if Limbo preserves player inventories. We'll check again in a
        // low-priority event handler to give other mods a chance to save the
        // player if Limbo does _not_ preserve inventories.

        Entity entity = event.entity;
        // Deaths are the server's. A mod that kills a player on the client as well (Blood Magic's sacrificial dagger)
        // fires this there too, where there's no Limbo to move them to. When the server is going to wake the player in
        // Limbo, the client's half of the death is cancelled too: left to run, it shrinks the player and flags them
        // dead. The client also takes the full health the server wakes them with: at 0 it opens the death screen and
        // counts deathTime up until the server's health arrives, and nothing counts it back, so the player stays
        // tilted on the floor though the server has them alive.
        if (entity.worldObj.isRemote) {
            if (entity instanceof EntityPlayer && wakesInLimbo(entity.worldObj.provider)) {
                EntityPlayer player = (EntityPlayer) entity;
                player.setHealth(player.getMaxHealth());
                player.deathTime = 0;
                event.setCanceled(true);
            }
            return true;
        }

        if (properties.LimboEnabled && properties.LimboReturnsInventoryEnabled
            && entity instanceof EntityPlayer
            && isValidSourceForLimbo(entity.worldObj.provider)) {
            if (entity.worldObj.provider instanceof PocketProvider) {
                EntityPlayer player = (EntityPlayer) entity;
                if (PostponedLimbo.postpone(player, event.source)) {
                    return false;
                }
                DimDoors.deathTracker.addUsername(
                    player.getGameProfile()
                        .getName());
                revivePlayerInLimbo(player);
                event.setCanceled(true);
                return false;
            } else if (entity.worldObj.provider instanceof LimboProvider && event.source == DamageSource.outOfWorld) {
                EntityPlayer player = (EntityPlayer) entity;
                if (PostponedLimbo.postpone(player, event.source)) {
                    return false;
                }
                revivePlayerInLimbo(player);
                DimDoors
                    .sendChat(player, "Search for the dark red pools which accumulate in the lower reaches of Limbo");
                event.setCanceled(true);
                return false;
            }
        }
        // Inside Limbo, where the check above never applies
        if (properties.LimboEnabled && properties.LimboReturnsInventoryEnabled
            && entity instanceof EntityPlayer
            && isSeamlessLimboDeath(entity.worldObj.provider)) {
            if (PostponedLimbo.postpone((EntityPlayer) entity, event.source)) {
                return false;
            }
            revivePlayerInLimbo((EntityPlayer) entity);
            event.setCanceled(true);
            return false;
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public boolean onDeathWithLowPriority(LivingDeathEvent event) {
        // This low-priority handler gives mods a chance to save a player from
        // death before we apply teleporting them to Limbo _without_ preserving
        // their inventory. We also check if the player died in a pocket
        // dimension and record it, regardless of whether the player will be
        // sent to Limbo.

        Entity entity = event.entity;
        if (entity.worldObj.isRemote) return true;

        if (entity instanceof EntityPlayer && isValidSourceForLimbo(entity.worldObj.provider)) {
            EntityPlayer player = (EntityPlayer) entity;
            DimDoors.deathTracker.addUsername(
                player.getGameProfile()
                    .getName());

            if (properties.LimboEnabled && !properties.LimboReturnsInventoryEnabled
                && !PostponedLimbo.postpone(player, event.source)) {
                leaveInventory(player, event.source);
                revivePlayerInLimbo(player);
                event.setCanceled(true);
            }
            return false;
        }
        if (entity instanceof EntityPlayer && properties.LimboEnabled
            && !properties.LimboReturnsInventoryEnabled
            && isSeamlessLimboDeath(entity.worldObj.provider)) {
            if (PostponedLimbo.postpone((EntityPlayer) entity, event.source)) {
                return false;
            }
            leaveInventory((EntityPlayer) entity, event.source);
            revivePlayerInLimbo((EntityPlayer) entity);
            event.setCanceled(true);
            return false;
        }
        return true;
    }

    /**
     * Whether a player dying here is sent to Limbo instead, as far as the client can tell: the server decides, and the
     * world's Universal Limbo setting is only known where the server runs.
     */
    private boolean wakesInLimbo(WorldProvider provider) {
        if (!properties.LimboEnabled) return false;
        if (provider instanceof PocketProvider || isSeamlessLimboDeath(provider)) return true;
        return worldProperties != null && worldProperties.UniversalLimboEnabled
            && provider.dimensionId != properties.LimboDimensionID;
    }

    /** Whether dying here wakes a player up again in Limbo without the death screen. */
    private boolean isSeamlessLimboDeath(WorldProvider provider) {
        return provider instanceof LimboProvider && properties.HardcoreLimboEnabled && properties.SeamlessLimboDeath;
    }

    /**
     * The items a player loses on the way into Limbo: dropped where they died, as a normal death drops them (graves and
     * similar mods see PlayerDropsEvent), or destroyed as Dimensional Doors always did. keepInventory keeps them.
     */
    private void leaveInventory(EntityPlayer player, DamageSource source) {
        if (player.worldObj.getGameRules()
            .getGameRuleBooleanValue("keepInventory")) {
            return;
        }
        if (!properties.LimboDropsInventory) {
            player.inventory.clearInventory(null, -1);
            return;
        }
        player.captureDrops = true;
        player.capturedDrops.clear();
        player.inventory.dropAllItems();
        player.captureDrops = false;
        PlayerDropsEvent drops = new PlayerDropsEvent(player, source, player.capturedDrops, false);
        if (!MinecraftForge.EVENT_BUS.post(drops)) {
            for (EntityItem item : player.capturedDrops) {
                player.joinEntityItemWithWorld(item);
            }
        }
    }

    private boolean isValidSourceForLimbo(WorldProvider provider) {
        // Returns whether a given world is a valid place for sending a player
        // to Limbo. We can send someone to Limbo from a certain dimension if
        // Universal Limbo is enabled and the source dimension is not Limbo, or
        // if the source dimension is a pocket dimension.

        return (worldProperties.UniversalLimboEnabled && provider.dimensionId != properties.LimboDimensionID)
            || (provider instanceof PocketProvider);
    }

    private void revivePlayerInLimbo(EntityPlayer player) {
        player.extinguish();
        player.clearActivePotions();
        player.setHealth(player.getMaxHealth());
        player.getFoodStats()
            .addStats(MAX_FOOD_LEVEL, 0);
        Point4D destination = LimboProvider.getLimboSkySpawn(player, properties);
        // The move waits for the end of the tick: the death may have come while a world ticks its entities
        if (player instanceof EntityPlayerMP) {
            DimDoors.limboArrivals.schedule((EntityPlayerMP) player, destination);
        } else {
            DDTeleporter.teleportEntity(player, destination, false);
        }
    }

    @SubscribeEvent
    public void onWorldSave(WorldEvent.Save event) {
        if (event.world.provider.dimensionId == 0) {
            PocketManager.save(true);

            if (DimDoors.deathTracker != null && DimDoors.deathTracker.isModified()) {
                DimDoors.deathTracker.writeToFile();
            }
        }
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        // Schedule rift regeneration for any links located in this chunk.
        // This event runs on both the client and server. Allow server only.
        // Also, check that PocketManager is loaded, because onChunkLoad() can
        // fire while chunks are being initialized in a new world, before
        // onWorldLoad() fires.
        Chunk chunk = event.getChunk();
        if (!chunk.worldObj.isRemote && PocketManager.isLoaded()) {
            NewDimData dimension = PocketManager.createDimensionData(chunk.worldObj);
            for (DimLink link : dimension.getChunkLinks(chunk.xPosition, chunk.zPosition)) {
                regenerator.scheduleSlowRegeneration(link);
            }
        }
    }
}
