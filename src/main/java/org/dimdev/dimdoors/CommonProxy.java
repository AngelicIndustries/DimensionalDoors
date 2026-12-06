package org.dimdev.dimdoors;

import java.io.File;
import java.io.FileOutputStream;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.dimdev.dimdoors.blocks.BaseDimDoor;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.tileentities.TileEntityDimDoor;
import org.dimdev.dimdoors.tileentities.TileEntityRift;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.network.IGuiHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class CommonProxy implements IGuiHandler {

    public static String BLOCK_PNG = "/PocketBlockTextures.png";
    public static String ITEM_PNG = "/PocketItemTextures.png";
    public static String RIFT_PNG = "/RIFT.png";
    public static String RIFT2_PNG = "/RIFT2.png";
    public static String WARP_PNG = "/WARP.png";

    public void registerRenderers() {}

    public void registerEntity(Class<? extends Entity> entity, String entityname, int id, Object mod, int trackingrange,
        int updateFreq, boolean updatevelo) {}

    @Override
    public Object getServerGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }

    @Override
    public Object getClientGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }

    public void loadTextures() {}

    /** A red portal particle around a player a Monolith is about to take (client only). */
    public void spawnMonolithParticle(World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

    public void spawnRiftParticle(World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

    public void writeNBTToFile(World world) {
        boolean flag = true;

        try {
            File dataStore = world.getSaveHandler()
                .getMapFileFromName("idcounts");
            String dirFolder = dataStore.getCanonicalPath();
            dirFolder = dirFolder.replace("idcounts.dat", "");

            if (!flag) {
                dirFolder.replace(
                    "saves/",
                    FMLCommonHandler.instance()
                        .getMinecraftServerInstance()
                        .getFolderName());
            }

            File file = new File(dirFolder, "GGMData.dat");

            if (!file.exists()) {
                file.createNewFile();
            }

            FileOutputStream fileoutputstream = new FileOutputStream(file);
            NBTTagCompound nbttagcompound = new NBTTagCompound();

            CompressedStreamTools.writeCompressed(nbttagcompound, fileoutputstream);
            fileoutputstream.close();
        } catch (Exception exception) {
            // exception.printStackTrace();

            if (!(exception instanceof NullPointerException)) {}

            flag = false;
        }
    }

    public void readNBTFromFile(World world) {
        boolean flag = true;

        try {
            File dataStore = world.getSaveHandler()
                .getMapFileFromName("idcounts");
            String dirFolder = dataStore.getCanonicalPath();
            dirFolder = dirFolder.replace("idcounts.dat", "");

            if (!flag) {
                dirFolder.replace(
                    "saves/",
                    FMLCommonHandler.instance()
                        .getMinecraftServerInstance()
                        .getFolderName());
            }

            File file = new File(dirFolder, "GGMData.dat");

            if (!file.exists()) {
                file.createNewFile();
                FileOutputStream fileoutputstream = new FileOutputStream(file);
                NBTTagCompound nbttagcompound = new NBTTagCompound();

                CompressedStreamTools.writeCompressed(nbttagcompound, fileoutputstream);
                fileoutputstream.close();
            }

            /*
             * FileInputStream fileinputstream = new FileInputStream(file);
             * NBTTagCompound nbttagcompound = CompressedStreamTools.readCompressed(fileinputstream);
             * fileinputstream.close();
             */
        } catch (Exception exception) {
            // exception.printStackTrace();

            if (!(exception instanceof NullPointerException)) {}

            flag = false;
        }
    }

    public void printStringClient(String string) {

    }

    public void updateDoorTE(BaseDimDoor door, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityDimDoor) {
            int metadata = world.getBlockMetadata(x, y, z);
            TileEntityDimDoor dimTile = (TileEntityDimDoor) tile;
            dimTile.openOrClosed = door.isDoorOnRift(world, x, y, z) && door.isUpperDoorBlock(metadata);
            dimTile.orientation = door.func_150012_g(world, x, y, z) & 7;
            dimTile.lockStatus = door.getLockStatus(world, x, y, z);
        }
    }

    /** Shows every rift's core for a while, after a rift tool misses (client only). */
    public void highlightRiftCores() {}

    /**
     * A Rift Remover or Rift Stabilizer missed: shows the rift cores, with a shimmer as they light up (client only).
     */
    public void riftToolMissed() {}

    /** Client: a rift has started closing, seen for the first time. */
    public void riftClosing(TileEntityRift rift) {}

    /** Client: a rift's tile entity has gone, perhaps for a door set on it. */
    public void riftReplaced(TileEntityRift rift) {}

    public void registerSidedHooks(DDProperties properties) {
        new ServerPacketHandler();
    }

    public EntityPlayer getMessagePlayer(MessageContext ctx) {
        return ctx.getServerHandler().playerEntity;
    }
}
