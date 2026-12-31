package net.minecraft.nbt;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.util.UUID;
import net.minecraft.text.StringUtils;
import net.ornithemc.feather.constants.NbtTypes;

public final class NbtUtils {
    public static GameProfile readProfile(NbtCompound nbt) {
        String string = null;
        String string2 = null;
        if (nbt.contains("Name", NbtTypes.STRING)) {
            string = nbt.getString("Name");
        }

        if (nbt.contains("Id", NbtTypes.STRING)) {
            string2 = nbt.getString("Id");
        }

        if (StringUtils.isStringEmpty(string) && StringUtils.isStringEmpty(string2)) {
            return null;
        }

        UUID uUID;
        try {
            uUID = UUID.fromString(string2);
        } catch (Throwable throwable) {
            uUID = null;
        }

        GameProfile gameProfile = new GameProfile(uUID, string);
        if (nbt.contains("Properties", NbtTypes.COMPOUND)) {
            NbtCompound nbtCompound = nbt.getCompound("Properties");

            for (String string3 : nbtCompound.getKeys()) {
                NbtList nbtList = nbtCompound.getList(string3, NbtTypes.COMPOUND);

                for (int i = 0; i < nbtList.size(); i++) {
                    NbtCompound nbtCompound2 = nbtList.getCompound(i);
                    String string4 = nbtCompound2.getString("Value");
                    if (nbtCompound2.contains("Signature", NbtTypes.STRING)) {
                        gameProfile.getProperties().put(string3, new Property(string3, string4, nbtCompound2.getString("Signature")));
                    } else {
                        gameProfile.getProperties().put(string3, new Property(string3, string4));
                    }
                }
            }
        }

        return gameProfile;
    }

    public static NbtCompound writeProfile(NbtCompound nbt, GameProfile profile) {
        if (!StringUtils.isStringEmpty(profile.getName())) {
            nbt.putString("Name", profile.getName());
        }

        if (profile.getId() != null) {
            nbt.putString("Id", profile.getId().toString());
        }

        if (!profile.getProperties().isEmpty()) {
            NbtCompound nbtCompound = new NbtCompound();

            for (String string : profile.getProperties().keySet()) {
                NbtList nbtList = new NbtList();

                for (Property property : profile.getProperties().get(string)) {
                    NbtCompound nbtCompound2 = new NbtCompound();
                    nbtCompound2.putString("Value", property.getValue());
                    if (property.hasSignature()) {
                        nbtCompound2.putString("Signature", property.getSignature());
                    }

                    nbtList.addElement(nbtCompound2);
                }

                nbtCompound.put(string, nbtList);
            }

            nbt.put("Properties", nbtCompound);
        }

        return nbt;
    }

    public static boolean matches(NbtElement element1, NbtElement element2, boolean recurseLists) {
        if (element1 == element2) {
            return true;
        }

        if (element1 == null) {
            return true;
        }

        if (element2 == null) {
            return false;
        }

        if (!element1.getClass().equals(element2.getClass())) {
            return false;
        }

        if (element1 instanceof NbtCompound) {
            NbtCompound nbtCompound = (NbtCompound)element1;
            NbtCompound nbtCompound2 = (NbtCompound)element2;

            for (String string : nbtCompound.getKeys()) {
                NbtElement nbtElement = nbtCompound.get(string);
                if (!matches(nbtElement, nbtCompound2.get(string), recurseLists)) {
                    return false;
                }
            }

            return true;
        } else if (element1 instanceof NbtList && recurseLists) {
            NbtList nbtList = (NbtList)element1;
            NbtList nbtList2 = (NbtList)element2;
            if (nbtList.size() == 0) {
                return nbtList2.size() == 0;
            }

            for (int i = 0; i < nbtList.size(); i++) {
                NbtElement nbtElement2 = nbtList.getElement(i);
                boolean bl = false;

                for (int j = 0; j < nbtList2.size(); j++) {
                    if (matches(nbtElement2, nbtList2.getElement(j), recurseLists)) {
                        bl = true;
                        break;
                    }
                }

                if (!bl) {
                    return false;
                }
            }

            return true;
        } else {
            return element1.equals(element2);
        }
    }
}
