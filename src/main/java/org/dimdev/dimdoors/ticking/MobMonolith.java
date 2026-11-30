package org.dimdev.dimdoors.ticking;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.core.DDTeleporter;
import org.dimdev.dimdoors.util.Point4D;
import org.dimdev.dimdoors.world.LimboProvider;
import org.dimdev.dimdoors.world.PocketProvider;

public class MobMonolith extends EntityFlying implements IMob {

    private static final short MAX_AGGRO = 250;
    /** The eye is fully open at this aggro; the aggro proper (sounds, particles, the pull) starts just before. */
    private static final short EYE_OPEN = 100;
    private static final short AGGRO_START = EYE_OPEN;
    /** How fast the eye opens on a player in sight, per tick. */
    private static final short OPENING_RATE = 8;
    // An unseen player nearby opens the eye this far at most, never into the aggro
    private static final int MAX_TEXTURE_STATE = 18;
    private static final int MAX_SOUND_COOLDOWN = 200;
    private static final int AGGRO_WATCHER_INDEX = 16;

    private static final float WIDTH = 3f;
    private static final float HEIGHT = 3f;
    private static final float EYE_HEIGHT = HEIGHT / 2;

    public float pitchLevel;
    private short aggro = 0;
    /** The part of a tick's aggro that doesn't make a whole point yet, for teleport times that don't divide evenly. */
    private float aggroCarry = 0;
    private int soundTime = 0;

    private static DDProperties properties = null;

    public MobMonolith(World world) {
        super(world);
        this.setSize(WIDTH, HEIGHT);
        this.noClip = true;
        if (properties == null) properties = DDProperties.instance();
    }

    public boolean isDangerous() {
        return properties.MonolithTeleportationEnabled && (properties.LimboDimensionID != worldObj.provider.dimensionId
            || !properties.DangerousLimboMonolithsDisabled);
    }

    @Override
    protected void damageEntity(DamageSource par1DamageSource, float par2) {}

    @Override
    public boolean attackEntityFrom(DamageSource par1DamageSource, float par2) {
        if (par1DamageSource != DamageSource.inWall) {
            this.aggro = MAX_AGGRO;
        }
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return null;
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity par1Entity) {
        return null;
    }

    @Override
    public boolean canDespawn() {
        return false;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap()
            .getAttributeInstance(SharedMonsterAttributes.maxHealth)
            .setBaseValue(57005);
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    /**
     * Monoliths never move. Vanilla pushed one off any player or mob inside its box, and since it passes through blocks
     * it slid into the ground, where its eye can't be seen.
     */
    @Override
    public void moveEntity(double x, double y, double z) {}

    @Override
    public float getEyeHeight() {
        return EYE_HEIGHT;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        // Add a short for the aggro level
        this.dataWatcher.addObject(AGGRO_WATCHER_INDEX, Short.valueOf((short) 0));
    }

    @Override
    public boolean isEntityAlive() {
        return false;
    }

    @Override
    public void onEntityUpdate() {
        // Remove this Monolith if it's not in Limbo or in a pocket dimension
        if (!(this.worldObj.provider.dimensionId == properties.LimboDimensionID
            || this.worldObj.provider instanceof PocketProvider)) {
            this.setDead();
            super.onEntityUpdate();
            return;
        }

        super.onEntityUpdate();

        // Check for players and update aggro levels even if there are no players in range
        EntityPlayer player = this.worldObj.getClosestPlayerToEntity(this, DDProperties.instance().MonolithAggroRange);
        boolean visibility = player != null && player.canEntityBeSeen(this);
        this.updateAggroLevel(player, visibility, player != null ? this.getDistanceToEntity(player) : Float.MAX_VALUE);

        // Change orientation and face a player if one is in range
        if (player != null) {
            this.facePlayer(player);
            if (!this.worldObj.isRemote && isDangerous()) {
                // Play sounds on the server side, if the player isn't in Limbo.
                // Limbo is excluded to avoid drowning out its background music.
                // Also, since it's a large open area with many Monoliths, some
                // of the sounds that would usually play for a moment would
                // keep playing constantly and would get very annoying.
                this.playSounds(player);
            }

            if (visibility) {
                // Only spawn particles on the client side and outside Limbo
                if (this.worldObj.isRemote && isDangerous() && isAggroed()) {
                    this.spawnParticles(player);
                }

                // Teleport the target player if various conditions are met
                if (aggro >= MAX_AGGRO && !this.worldObj.isRemote
                    && properties.MonolithTeleportationEnabled
                    && !player.capabilities.isCreativeMode
                    && isDangerous()) {
                    this.aggro = 0;
                    Point4D destination = LimboProvider.getLimboSkySpawn(player, properties);
                    DDTeleporter.teleportEntity(player, destination, false);
                    player.worldObj.playSoundAtEntity(player, DimDoors.modid + ":crack", 13, 1);
                }
            }
        }
    }

    private void updateAggroLevel(EntityPlayer player, boolean visibility, float distance) {
        // If we're working on the server side, adjust aggro level
        // If we're working on the client side, retrieve aggro level from dataWatcher
        if (!this.worldObj.isRemote) {
            // Server side...
            // A player in sight close by opens the eye, quickly; once it's aggroed it follows them out to the aggro
            // range
            if (visibility && (isAggroed() || distance <= properties.MonolithNoticeRange)) {
                if (aggro < EYE_OPEN) {
                    aggro += isDangerous() ? OPENING_RATE : 36;
                } else if (this.worldObj.provider.dimensionId == properties.LimboDimensionID) {
                    if (isDangerous()) addAggro(properties.LimboMonolithTeleportTime);
                    else aggro += 36;
                } else {
                    // Aggro increases faster outside of Limbo
                    addAggro(properties.MonolithTeleportTime);
                }
            } else if (player == null || !isAggroed()) {
                // Once it lets go (no player within the aggro range) or its aggro has run out, the eye shuts as fast
                // as it opened, and stays shut until a player comes near in sight, so it opens all at once
                if (player == null) aggro = (short) Math.min(aggro, AGGRO_START - 1);
                aggro -= OPENING_RATE;
            } else if (isDangerous()) {
                // A player out of sight but in range: the aggro runs out slowly, the eye open and on them
                aggro--;
            } else {
                aggro -= 3;
            }
            // Clamp the aggro level
            int maxAggro = isDangerous() ? MAX_AGGRO : 180;
            aggro = (short) MathHelper.clamp_int(aggro, 0, maxAggro);
            this.dataWatcher.updateObject(AGGRO_WATCHER_INDEX, Short.valueOf(aggro));
        } else {
            // Client side...
            aggro = this.dataWatcher.getWatchableObjectShort(AGGRO_WATCHER_INDEX);
        }
    }

    /** Adds a tick's aggro, at the rate that takes an open eye to the teleport in that many seconds. */
    private void addAggro(double seconds) {
        aggroCarry += (float) ((MAX_AGGRO - EYE_OPEN) / (seconds * 20));
        int whole = (int) aggroCarry;
        aggroCarry -= whole;
        aggro += whole;
    }

    public int getTextureState() {
        // The eye opens over the first part of the aggro
        return MathHelper.clamp_int(MAX_TEXTURE_STATE * aggro / EYE_OPEN, 0, MAX_TEXTURE_STATE);
    }

    /** Whether the eye is (almost) open and the aggro proper has started. */
    public boolean isAggroed() {
        return aggro >= AGGRO_START;
    }

    /**
     * Plays sounds at different levels of aggro, using soundTime to prevent too many sounds at once.
     *
     * @param entityPlayer
     */
    private void playSounds(EntityPlayer entityPlayer) {
        float aggroPercent = this.getAggroProgress();
        // The drone, notice and aggro sounds are the client's (MonolithSounds); monk played here before them
        if ((aggroPercent > 0.70) && this.soundTime < 100) {
            this.worldObj.playSoundEffect(
                entityPlayer.posX,
                entityPlayer.posY,
                entityPlayer.posZ,
                DimDoors.modid + ":tearing",
                1F,
                (float) (1 + this.rand.nextGaussian()));
            this.soundTime = 100 + this.rand.nextInt(75);
        }
        if ((aggroPercent > 0.80) && this.soundTime < 200) {
            this.worldObj.playSoundEffect(
                entityPlayer.posX,
                entityPlayer.posY,
                entityPlayer.posZ,
                DimDoors.modid + ":tearing",
                7,
                1F);
            this.soundTime = 250;
        }
        this.soundTime--;
    }

    private void spawnParticles(EntityPlayer player) {
        int count = 10 * aggro / MAX_AGGRO;
        for (int i = 1; i < count; ++i) {
            DimDoors.proxy.spawnMonolithParticle(
                player.worldObj,
                player.posX + (this.rand.nextDouble() - 0.5D) * this.width,
                player.posY + this.rand.nextDouble() * player.height - 0.75D,
                player.posZ + (this.rand.nextDouble() - 0.5D) * player.width,
                (this.rand.nextDouble() - 0.5D) * 2.0D,
                -this.rand.nextDouble(),
                (this.rand.nextDouble() - 0.5D) * 2.0D);
        }
    }

    public float getAggroProgress() {
        return ((float) aggro) / MAX_AGGRO;
    }

    /** How far the aggro has gone: 0 when it starts (the red particles) to 1 when the Monolith takes the player. */
    public float getAggroDepth() {
        return MathHelper.clamp_float((float) (aggro - AGGRO_START) / (MAX_AGGRO - AGGRO_START), 0, 1);
    }

    /** Vanilla's idle looking about, without the looking: a Monolith turns only to face a player. */
    @Override
    protected void updateEntityActionState() {
        float yaw = this.rotationYaw, pitch = this.rotationPitch, yawHead = this.rotationYawHead;
        super.updateEntityActionState();
        this.rotationYaw = yaw;
        this.rotationPitch = pitch;
        this.rotationYawHead = yawHead;
    }

    private void facePlayer(EntityPlayer player) {
        double d0 = player.posX - this.posX;
        double d1 = player.posZ - this.posZ;
        double d2 = (player.posY + player.getEyeHeight()) - (this.posY + this.getEyeHeight());
        double d3 = MathHelper.sqrt_double(d0 * d0 + d1 * d1);
        float f2 = (float) (Math.atan2(d1, d0) * 180.0D / Math.PI) - 90.0F;
        this.pitchLevel = (float) -((Math.atan(d2 / d3)) * 180.0D / Math.PI);
        this.rotationYaw = f2;
        this.rotationYawHead = f2;
        this.renderYawOffset = this.rotationYaw;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound rootTag) {
        super.writeEntityToNBT(rootTag);
        rootTag.setInteger("Aggro", this.aggro);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound rootTag) {
        super.readEntityFromNBT(rootTag);

        // Load Monoliths with half aggro so they don't teleport players instantly
        this.aggro = (short) (rootTag.getInteger("Aggro") / 2);
    }

    @Override
    public boolean getCanSpawnHere() {
        @SuppressWarnings("rawtypes")
        List list = this.worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            AxisAlignedBB.getBoundingBox(
                this.posX - 15,
                posY - 4,
                this.posZ - 15,
                this.posX + 15,
                this.posY + 15,
                this.posZ + 15));

        if (this.worldObj.provider.dimensionId == DDProperties.instance().LimboDimensionID) {
            if (list.size() > 0) {
                return false;
            }

        } else if (this.worldObj.provider instanceof PocketProvider) {
            if (list.size() > 5 || this.worldObj.canBlockSeeTheSky((int) this.posX, (int) this.posY, (int) this.posZ)) {
                return false;
            }
        }
        return this.worldObj.checkNoEntityCollision(this.boundingBox)
            && this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox)
                .isEmpty()
            && !this.worldObj.isAnyLiquid(this.boundingBox);
    }
}
