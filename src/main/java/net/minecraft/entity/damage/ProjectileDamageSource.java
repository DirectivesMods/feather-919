package net.minecraft.entity.damage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.locale.I18n;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

public class ProjectileDamageSource extends EntityDamageSource {
    private Entity shooter;

    public ProjectileDamageSource(String name, Entity projectile, Entity shooter) {
        super(name, projectile);
        this.shooter = shooter;
    }

    @Override
    public Entity getSource() {
        return this.source;
    }

    @Override
    public Entity getAttacker() {
        return this.shooter;
    }

    @Override
    public Text getDeathMessage(LivingEntity entity) {
        Text text = this.shooter == null ? this.source.getDisplayName() : this.shooter.getDisplayName();
        ItemStack itemStack = this.shooter instanceof LivingEntity ? ((LivingEntity)this.shooter).getDisplayItemInHand() : null;
        String string = "death.attack." + this.name;
        String string2 = string + ".item";
        return itemStack != null && itemStack.hasCustomHoverName() && I18n.hasTranslation(string2)
            ? new TranslatableText(string2, entity.getDisplayName(), text, itemStack.getDisplayName())
            : new TranslatableText(string, entity.getDisplayName(), text);
    }
}
