package net.minecraft.entity.projectile;

import java.util.List;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class PotionEntity extends ThrownEntity {
    private ItemStack potion;

    public PotionEntity(World world) {
        super(world);
    }

    public PotionEntity(World world, LivingEntity thrower, int statusEffect) {
        this(world, thrower, new ItemStack(Items.POTION, 1, statusEffect));
    }

    public PotionEntity(World world, LivingEntity thrower, ItemStack statusEffect) {
        super(world, thrower);
        this.potion = statusEffect;
    }

    public PotionEntity(World world, double x, double y, double z, int statusEffect) {
        this(world, x, y, z, new ItemStack(Items.POTION, 1, statusEffect));
    }

    public PotionEntity(World world, double x, double y, double z, ItemStack statusEffect) {
        super(world, x, y, z);
        this.potion = statusEffect;
    }

    @Override
    protected float getGravity() {
        return 0.05F;
    }

    @Override
    protected float getPower() {
        return 0.5F;
    }

    @Override
    protected float getStartPitchOffset() {
        return -20.0F;
    }

    public void setPotion(int damage) {
        if (this.potion == null) {
            this.potion = new ItemStack(Items.POTION, 1, 0);
        }

        this.potion.setDamage(damage);
    }

    public int getPotion() {
        if (this.potion == null) {
            this.potion = new ItemStack(Items.POTION, 1, 0);
        }

        return this.potion.getMetadata();
    }

    @Override
    protected void onCollision(HitResult result) {
        if (!this.world.isClient) {
            List<StatusEffectInstance> list = Items.POTION.getPotionEffects(this.potion);
            if (list != null && !list.isEmpty()) {
                Box box = this.getShape().grown(4.0, 2.0, 4.0);
                List<LivingEntity> list2 = this.world.getEntitiesOfType(LivingEntity.class, box);
                if (!list2.isEmpty()) {
                    for (LivingEntity livingEntity : list2) {
                        double d = this.squaredDistanceTo(livingEntity);
                        if (d < 16.0) {
                            double e = 1.0 - Math.sqrt(d) / 4.0;
                            if (livingEntity == result.entity) {
                                e = 1.0;
                            }

                            for (StatusEffectInstance statusEffectInstance : list) {
                                int i = statusEffectInstance.getId();
                                if (StatusEffect.BY_ID[i].isInstant()) {
                                    StatusEffect.BY_ID[i].affectHealth(this, this.getThrower(), livingEntity, statusEffectInstance.getAmplifier(), e);
                                } else {
                                    int j = (int)(e * statusEffectInstance.getDuration() + 0.5);
                                    if (j > 20) {
                                        livingEntity.addStatusEffect(new StatusEffectInstance(i, j, statusEffectInstance.getAmplifier()));
                                    }
                                }
                            }
                        }
                    }
                }
            }

            this.world.doEvent(2002, new BlockPos(this), this.getPotion());
            this.remove();
        }
    }

    @Override
    public void readCustomNbt(NbtCompound nbt) {
        super.readCustomNbt(nbt);
        if (nbt.contains("Potion", NbtTypes.COMPOUND)) {
            this.potion = ItemStack.fromNbt(nbt.getCompound("Potion"));
        } else {
            this.setPotion(nbt.getInt("potionValue"));
        }

        if (this.potion == null) {
            this.remove();
        }
    }

    @Override
    public void writeCustomNbt(NbtCompound nbt) {
        super.writeCustomNbt(nbt);
        if (this.potion != null) {
            nbt.put("Potion", this.potion.writeNbt(new NbtCompound()));
        }
    }
}
