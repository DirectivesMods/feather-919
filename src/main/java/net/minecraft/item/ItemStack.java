package net.minecraft.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.UnbreakingEnchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.attribute.AttributeModifier;
import net.minecraft.entity.living.attribute.EntityAttributes;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.resource.Identifier;
import net.minecraft.stat.Stats;
import net.minecraft.text.Formatting;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public final class ItemStack {
    public static final DecimalFormat MODIFIER_FORMAT = new DecimalFormat("#.###");
    public int size;
    public int popAnimationTime;
    private Item item;
    private NbtCompound nbt;
    private int metadata;
    private ItemFrameEntity itemFrame;
    private Block cachedMineBlockOverride = null;
    private boolean cachedMineBlockOverrideResult = false;
    private Block cachedPlaceOnBlockOverride = null;
    private boolean cachedPlaceOnBlockOverrideResult = false;

    public ItemStack(Block block) {
        this(block, 1);
    }

    public ItemStack(Block block, int size) {
        this(block, size, 0);
    }

    public ItemStack(Block block, int size, int metadata) {
        this(Item.byBlock(block), size, metadata);
    }

    public ItemStack(Item item) {
        this(item, 1);
    }

    public ItemStack(Item item, int size) {
        this(item, size, 0);
    }

    public ItemStack(Item item, int size, int metadata) {
        this.item = item;
        this.size = size;
        this.metadata = metadata;
        if (this.metadata < 0) {
            this.metadata = 0;
        }
    }

    public static ItemStack fromNbt(NbtCompound nbt) {
        ItemStack itemStack = new ItemStack();
        itemStack.readNbt(nbt);
        return itemStack.getItem() != null ? itemStack : null;
    }

    private ItemStack() {
    }

    public ItemStack split(int amount) {
        ItemStack itemStack = new ItemStack(this.item, amount, this.metadata);
        if (this.nbt != null) {
            itemStack.nbt = (NbtCompound)this.nbt.copy();
        }

        this.size -= amount;
        return itemStack;
    }

    public Item getItem() {
        return this.item;
    }

    public boolean useOn(PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        boolean bl = this.getItem().useOn(this, player, world, pos, face, faceX, faceY, faceZ);
        if (bl) {
            player.incrementStat(Stats.ITEMS_USED[Item.getId(this.item)]);
        }

        return bl;
    }

    public float getMiningSpeed(Block block) {
        return this.getItem().getMiningSpeed(this, block);
    }

    public ItemStack startUsing(World world, PlayerEntity player) {
        return this.getItem().startUsing(this, world, player);
    }

    public ItemStack finishUsing(World world, PlayerEntity player) {
        return this.getItem().finishUsing(this, world, player);
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        Identifier identifier = Item.REGISTRY.getKey(this.item);
        nbt.putString("id", identifier == null ? "minecraft:air" : identifier.toString());
        nbt.putByte("Count", (byte)this.size);
        nbt.putShort("Damage", (short)this.metadata);
        if (this.nbt != null) {
            nbt.put("tag", this.nbt);
        }

        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt.contains("id", NbtTypes.STRING)) {
            this.item = Item.byKey(nbt.getString("id"));
        } else {
            this.item = Item.byId(nbt.getShort("id"));
        }

        this.size = nbt.getByte("Count");
        this.metadata = nbt.getShort("Damage");
        if (this.metadata < 0) {
            this.metadata = 0;
        }

        if (nbt.contains("tag", NbtTypes.COMPOUND)) {
            this.nbt = nbt.getCompound("tag");
            if (this.item != null) {
                this.item.validateNbt(this.nbt);
            }
        }
    }

    public int getMaxSize() {
        return this.getItem().getMaxStackSize();
    }

    public boolean isStackable() {
        return this.getMaxSize() > 1 && (!this.isDamageable() || !this.isDamaged());
    }

    public boolean isDamageable() {
        if (this.item == null) {
            return false;
        } else {
            return this.item.getMaxDamage() <= 0 ? false : !this.hasNbt() || !this.getNbt().getBoolean("Unbreakable");
        }
    }

    public boolean hasCustomData() {
        return this.item.hasCustomData();
    }

    public boolean isDamaged() {
        return this.isDamageable() && this.metadata > 0;
    }

    public int getDamage() {
        return this.metadata;
    }

    public int getMetadata() {
        return this.metadata;
    }

    public void setDamage(int damage) {
        this.metadata = damage;
        if (this.metadata < 0) {
            this.metadata = 0;
        }
    }

    public int getMaxDamage() {
        return this.item.getMaxDamage();
    }

    public boolean takeDamage(int amount, Random random) {
        if (!this.isDamageable()) {
            return false;
        }

        if (amount > 0) {
            int i = EnchantmentHelper.getLevel(Enchantment.UNBREAKING.id, this);
            int j = 0;

            for (int k = 0; i > 0 && k < amount; k++) {
                if (UnbreakingEnchantment.shouldReduceDamage(this, i, random)) {
                    j++;
                }
            }

            amount -= j;
            if (amount <= 0) {
                return false;
            }
        }

        this.metadata += amount;
        return this.metadata > this.getMaxDamage();
    }

    public void takeDamageAndBreak(int amount, LivingEntity holder) {
        if (!(holder instanceof PlayerEntity) || !((PlayerEntity)holder).abilities.creativeMode) {
            if (this.isDamageable()) {
                if (this.takeDamage(amount, holder.getRandom())) {
                    holder.onBrokenItem(this);
                    this.size--;
                    if (holder instanceof PlayerEntity) {
                        PlayerEntity playerEntity = (PlayerEntity)holder;
                        playerEntity.incrementStat(Stats.ITEMS_BROKEN[Item.getId(this.item)]);
                        if (this.size == 0 && this.getItem() instanceof BowItem) {
                            playerEntity.clearItemInHand();
                        }
                    }

                    if (this.size < 0) {
                        this.size = 0;
                    }

                    this.metadata = 0;
                }
            }
        }
    }

    public void attack(LivingEntity target, PlayerEntity attacker) {
        boolean bl = this.item.attack(this, target, attacker);
        if (bl) {
            attacker.incrementStat(Stats.ITEMS_USED[Item.getId(this.item)]);
        }
    }

    public void mineBlock(World world, Block block, BlockPos pos, PlayerEntity player) {
        boolean bl = this.item.mineBlock(this, world, block, pos, player);
        if (bl) {
            player.incrementStat(Stats.ITEMS_USED[Item.getId(this.item)]);
        }
    }

    public boolean canMineBlock(Block block) {
        return this.item.canMineBlock(block);
    }

    public boolean interact(PlayerEntity player, LivingEntity entity) {
        return this.item.interact(this, player, entity);
    }

    public ItemStack copy() {
        ItemStack itemStack = new ItemStack(this.item, this.size, this.metadata);
        if (this.nbt != null) {
            itemStack.nbt = (NbtCompound)this.nbt.copy();
        }

        return itemStack;
    }

    public static boolean matchesNbt(ItemStack stack1, ItemStack stack2) {
        if (stack1 == null && stack2 == null) {
            return true;
        } else if (stack1 == null || stack2 == null) {
            return false;
        } else {
            return stack1.nbt == null && stack2.nbt != null ? false : stack1.nbt == null || stack1.nbt.equals(stack2.nbt);
        }
    }

    public static boolean matches(ItemStack stack1, ItemStack stack2) {
        if (stack1 == null && stack2 == null) {
            return true;
        } else {
            return stack1 != null && stack2 != null ? stack1.matches(stack2) : false;
        }
    }

    private boolean matches(ItemStack other) {
        if (this.size != other.size) {
            return false;
        } else if (this.item != other.item) {
            return false;
        } else if (this.metadata != other.metadata) {
            return false;
        } else {
            return this.nbt == null && other.nbt != null ? false : this.nbt == null || this.nbt.equals(other.nbt);
        }
    }

    public static boolean matchesItem(ItemStack stack1, ItemStack stack2) {
        if (stack1 == null && stack2 == null) {
            return true;
        } else {
            return stack1 != null && stack2 != null ? stack1.matchesItem(stack2) : false;
        }
    }

    public boolean matchesItem(ItemStack other) {
        return other != null && this.item == other.item && this.metadata == other.metadata;
    }

    public String getTranslationKey() {
        return this.item.getTranslationKey(this);
    }

    public static ItemStack copyOf(ItemStack stack) {
        return stack == null ? null : stack.copy();
    }

    @Override
    public String toString() {
        return this.size + "x" + this.item.getTranslationKey() + "@" + this.metadata;
    }

    public void tick(World world, Entity entity, int slot, boolean selected) {
        if (this.popAnimationTime > 0) {
            this.popAnimationTime--;
        }

        this.item.tick(this, world, entity, slot, selected);
    }

    public void onResult(World world, PlayerEntity player, int amount) {
        player.incrementStat(Stats.ITEMS_CRAFTED[Item.getId(this.item)], amount);
        this.item.onResult(this, world, player);
    }

    public boolean isEqualForHoldAnimation(ItemStack stack) {
        return this.matches(stack);
    }

    public int getUseDuration() {
        return this.getItem().getUseDuration(this);
    }

    public UseAction getUseAction() {
        return this.getItem().getUseAction(this);
    }

    public void stopUsing(World world, PlayerEntity player, int remainingUseTime) {
        this.getItem().stopUsing(this, world, player, remainingUseTime);
    }

    public boolean hasNbt() {
        return this.nbt != null;
    }

    public NbtCompound getNbt() {
        return this.nbt;
    }

    public NbtCompound getNbt(String key, boolean orCreate) {
        if (this.nbt != null && this.nbt.contains(key, NbtTypes.COMPOUND)) {
            return this.nbt.getCompound(key);
        } else if (orCreate) {
            NbtCompound nbtCompound = new NbtCompound();
            this.addToNbt(key, nbtCompound);
            return nbtCompound;
        } else {
            return null;
        }
    }

    public NbtList getEnchantments() {
        return this.nbt == null ? null : this.nbt.getList("ench", NbtTypes.COMPOUND);
    }

    public void setNbt(NbtCompound nbt) {
        this.nbt = nbt;
    }

    public String getHoverName() {
        String string = this.getItem().getName(this);
        if (this.nbt != null && this.nbt.contains("display", NbtTypes.COMPOUND)) {
            NbtCompound nbtCompound = this.nbt.getCompound("display");
            if (nbtCompound.contains("Name", NbtTypes.STRING)) {
                string = nbtCompound.getString("Name");
            }
        }

        return string;
    }

    public ItemStack setHoverName(String name) {
        if (this.nbt == null) {
            this.nbt = new NbtCompound();
        }

        if (!this.nbt.contains("display", NbtTypes.COMPOUND)) {
            this.nbt.put("display", new NbtCompound());
        }

        this.nbt.getCompound("display").putString("Name", name);
        return this;
    }

    public void resetHoverName() {
        if (this.nbt != null) {
            if (this.nbt.contains("display", NbtTypes.COMPOUND)) {
                NbtCompound nbtCompound = this.nbt.getCompound("display");
                nbtCompound.remove("Name");
                if (nbtCompound.isEmpty()) {
                    this.nbt.remove("display");
                    if (this.nbt.isEmpty()) {
                        this.setNbt(null);
                    }
                }
            }
        }
    }

    public boolean hasCustomHoverName() {
        if (this.nbt == null) {
            return false;
        } else {
            return !this.nbt.contains("display", NbtTypes.COMPOUND) ? false : this.nbt.getCompound("display").contains("Name", NbtTypes.STRING);
        }
    }

    public List<String> getTooltip(PlayerEntity player, boolean advanced) {
        List<String> list = Lists.newArrayList();
        String string = this.getHoverName();
        if (this.hasCustomHoverName()) {
            string = Formatting.ITALIC + string;
        }

        string = string + Formatting.RESET;
        if (advanced) {
            String string2 = "";
            if (string.length() > 0) {
                string = string + " (";
                string2 = ")";
            }

            int i = Item.getId(this.item);
            if (this.hasCustomData()) {
                string = string + String.format("#%04d/%d%s", i, this.metadata, string2);
            } else {
                string = string + String.format("#%04d%s", i, string2);
            }
        } else if (!this.hasCustomHoverName() && this.item == Items.FILLED_MAP) {
            string = string + " #" + this.metadata;
        }

        list.add(string);
        int j = 0;
        if (this.hasNbt() && this.nbt.contains("HideFlags", 99)) {
            j = this.nbt.getInt("HideFlags");
        }

        if ((j & 32) == 0) {
            this.item.addHoverText(this, player, list, advanced);
        }

        if (this.hasNbt()) {
            if ((j & 1) == 0) {
                NbtList nbtList = this.getEnchantments();
                if (nbtList != null) {
                    for (int k = 0; k < nbtList.size(); k++) {
                        int l = nbtList.getCompound(k).getShort("id");
                        int m = nbtList.getCompound(k).getShort("lvl");
                        if (Enchantment.byId(l) != null) {
                            list.add(Enchantment.byId(l).getName(m));
                        }
                    }
                }
            }

            if (this.nbt.contains("display", NbtTypes.COMPOUND)) {
                NbtCompound nbtCompound = this.nbt.getCompound("display");
                if (nbtCompound.contains("color", NbtTypes.INT)) {
                    if (advanced) {
                        list.add("Color: #" + Integer.toHexString(nbtCompound.getInt("color")).toUpperCase());
                    } else {
                        list.add(Formatting.ITALIC + I18n.translate("item.dyed"));
                    }
                }

                if (nbtCompound.getType("Lore") == NbtTypes.LIST) {
                    NbtList nbtList2 = nbtCompound.getList("Lore", NbtTypes.STRING);
                    if (nbtList2.size() > 0) {
                        for (int n = 0; n < nbtList2.size(); n++) {
                            list.add(Formatting.DARK_PURPLE + "" + Formatting.ITALIC + nbtList2.getString(n));
                        }
                    }
                }
            }
        }

        Multimap<String, AttributeModifier> multimap = this.getAttributeModifiers();
        if (!multimap.isEmpty() && (j & 2) == 0) {
            list.add("");

            for (Entry<String, AttributeModifier> entry : multimap.entries()) {
                AttributeModifier attributeModifier = entry.getValue();
                double d = attributeModifier.get();
                if (attributeModifier.getId() == Item.ATTACK_DAMAGE_MODIFIER_UUID) {
                    d += EnchantmentHelper.modifyDamage(this, MobType.UNDEFINED);
                }

                double f;
                if (attributeModifier.getOperation() != 1 && attributeModifier.getOperation() != 2) {
                    f = d;
                } else {
                    f = d * 100.0;
                }

                if (d > 0.0) {
                    list.add(
                        Formatting.BLUE
                            + I18n.translate(
                                "attribute.modifier.plus." + attributeModifier.getOperation(),
                                MODIFIER_FORMAT.format(f),
                                I18n.translate("attribute.name." + entry.getKey())
                            )
                    );
                } else if (d < 0.0) {
                    f *= -1.0;
                    list.add(
                        Formatting.RED
                            + I18n.translate(
                                "attribute.modifier.take." + attributeModifier.getOperation(),
                                MODIFIER_FORMAT.format(f),
                                I18n.translate("attribute.name." + entry.getKey())
                            )
                    );
                }
            }
        }

        if (this.hasNbt() && this.getNbt().getBoolean("Unbreakable") && (j & 4) == 0) {
            list.add(Formatting.BLUE + I18n.translate("item.unbreakable"));
        }

        if (this.hasNbt() && this.nbt.contains("CanDestroy", NbtTypes.LIST) && (j & 8) == 0) {
            NbtList nbtList3 = this.nbt.getList("CanDestroy", NbtTypes.STRING);
            if (nbtList3.size() > 0) {
                list.add("");
                list.add(Formatting.GRAY + I18n.translate("item.canBreak"));

                for (int o = 0; o < nbtList3.size(); o++) {
                    Block block = Block.byKey(nbtList3.getString(o));
                    if (block != null) {
                        list.add(Formatting.DARK_GRAY + block.getName());
                    } else {
                        list.add(Formatting.DARK_GRAY + "missingno");
                    }
                }
            }
        }

        if (this.hasNbt() && this.nbt.contains("CanPlaceOn", NbtTypes.LIST) && (j & 16) == 0) {
            NbtList nbtList4 = this.nbt.getList("CanPlaceOn", NbtTypes.STRING);
            if (nbtList4.size() > 0) {
                list.add("");
                list.add(Formatting.GRAY + I18n.translate("item.canPlace"));

                for (int p = 0; p < nbtList4.size(); p++) {
                    Block block2 = Block.byKey(nbtList4.getString(p));
                    if (block2 != null) {
                        list.add(Formatting.DARK_GRAY + block2.getName());
                    } else {
                        list.add(Formatting.DARK_GRAY + "missingno");
                    }
                }
            }
        }

        if (advanced) {
            if (this.isDamaged()) {
                list.add("Durability: " + (this.getMaxDamage() - this.getDamage()) + " / " + this.getMaxDamage());
            }

            list.add(Formatting.DARK_GRAY + Item.REGISTRY.getKey(this.item).toString());
            if (this.hasNbt()) {
                list.add(Formatting.DARK_GRAY + "NBT: " + this.getNbt().getKeys().size() + " tag(s)");
            }
        }

        return list;
    }

    public boolean hasEnchantmentGlint() {
        return this.getItem().hasEnchantmentGlint(this);
    }

    public Rarity getRarity() {
        return this.getItem().getRarity(this);
    }

    public boolean isEnchantable() {
        return !this.getItem().isEnchantable(this) ? false : !this.hasEnchantments();
    }

    public void addEnchantment(Enchantment enchantment, int level) {
        if (this.nbt == null) {
            this.setNbt(new NbtCompound());
        }

        if (!this.nbt.contains("ench", NbtTypes.LIST)) {
            this.nbt.put("ench", new NbtList());
        }

        NbtList nbtList = this.nbt.getList("ench", NbtTypes.COMPOUND);
        NbtCompound nbtCompound = new NbtCompound();
        nbtCompound.putShort("id", (short)enchantment.id);
        nbtCompound.putShort("lvl", (byte)level);
        nbtList.addElement(nbtCompound);
    }

    public boolean hasEnchantments() {
        return this.nbt != null && this.nbt.contains("ench", NbtTypes.LIST);
    }

    public void addToNbt(String key, NbtElement nbt) {
        if (this.nbt == null) {
            this.setNbt(new NbtCompound());
        }

        this.nbt.put(key, nbt);
    }

    public boolean canUseOnBlockInAdventureMode() {
        return this.getItem().canUseOnBlockInAdventureMode();
    }

    public boolean isInItemFrame() {
        return this.itemFrame != null;
    }

    public void setItemFrame(ItemFrameEntity itemFrame) {
        this.itemFrame = itemFrame;
    }

    public ItemFrameEntity getItemFrame() {
        return this.itemFrame;
    }

    public int getRepairCost() {
        return this.hasNbt() && this.nbt.contains("RepairCost", NbtTypes.INT) ? this.nbt.getInt("RepairCost") : 0;
    }

    public void setRepairCost(int cost) {
        if (!this.hasNbt()) {
            this.nbt = new NbtCompound();
        }

        this.nbt.putInt("RepairCost", cost);
    }

    public Multimap<String, AttributeModifier> getAttributeModifiers() {
        Multimap<String, AttributeModifier> multimap;
        if (this.hasNbt() && this.nbt.contains("AttributeModifiers", NbtTypes.LIST)) {
            multimap = HashMultimap.create();
            NbtList nbtList = this.nbt.getList("AttributeModifiers", NbtTypes.COMPOUND);

            for (int i = 0; i < nbtList.size(); i++) {
                NbtCompound nbtCompound = nbtList.getCompound(i);
                AttributeModifier attributeModifier = EntityAttributes.fromNbt(nbtCompound);
                if (attributeModifier != null
                    && attributeModifier.getId().getLeastSignificantBits() != 0L
                    && attributeModifier.getId().getMostSignificantBits() != 0L) {
                    multimap.put(nbtCompound.getString("AttributeName"), attributeModifier);
                }
            }
        } else {
            multimap = this.getItem().getDefaultAttributeModifiers();
        }

        return multimap;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public Text getDisplayName() {
        LiteralText literalText = new LiteralText(this.getHoverName());
        if (this.hasCustomHoverName()) {
            literalText.getStyle().setItalic(true);
        }

        Text text = new LiteralText("[").append(literalText).append("]");
        if (this.item != null) {
            NbtCompound nbtCompound = new NbtCompound();
            this.writeNbt(nbtCompound);
            text.getStyle().setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ITEM, new LiteralText(nbtCompound.toString())));
            text.getStyle().setColor(this.getRarity().formatting);
        }

        return text;
    }

    public boolean hasMineBlockOverride(Block block) {
        if (block == this.cachedMineBlockOverride) {
            return this.cachedMineBlockOverrideResult;
        }

        this.cachedMineBlockOverride = block;
        if (this.hasNbt() && this.nbt.contains("CanDestroy", NbtTypes.LIST)) {
            NbtList nbtList = this.nbt.getList("CanDestroy", NbtTypes.STRING);

            for (int i = 0; i < nbtList.size(); i++) {
                Block block2 = Block.byKey(nbtList.getString(i));
                if (block2 == block) {
                    this.cachedMineBlockOverrideResult = true;
                    return true;
                }
            }
        }

        this.cachedMineBlockOverrideResult = false;
        return false;
    }

    public boolean hasPlaceOnBlockOverride(Block block) {
        if (block == this.cachedPlaceOnBlockOverride) {
            return this.cachedPlaceOnBlockOverrideResult;
        }

        this.cachedPlaceOnBlockOverride = block;
        if (this.hasNbt() && this.nbt.contains("CanPlaceOn", NbtTypes.LIST)) {
            NbtList nbtList = this.nbt.getList("CanPlaceOn", NbtTypes.STRING);

            for (int i = 0; i < nbtList.size(); i++) {
                Block block2 = Block.byKey(nbtList.getString(i));
                if (block2 == block) {
                    this.cachedPlaceOnBlockOverrideResult = true;
                    return true;
                }
            }
        }

        this.cachedPlaceOnBlockOverrideResult = false;
        return false;
    }
}
