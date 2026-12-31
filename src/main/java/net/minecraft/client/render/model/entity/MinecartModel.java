package net.minecraft.client.render.model.entity;

import net.minecraft.client.render.model.Model;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.entity.Entity;

public class MinecartModel extends Model {
    public ModelPart[] minecartParts = new ModelPart[7];

    public MinecartModel() {
        this.minecartParts[0] = new ModelPart(this, 0, 10);
        this.minecartParts[1] = new ModelPart(this, 0, 0);
        this.minecartParts[2] = new ModelPart(this, 0, 0);
        this.minecartParts[3] = new ModelPart(this, 0, 0);
        this.minecartParts[4] = new ModelPart(this, 0, 0);
        this.minecartParts[5] = new ModelPart(this, 44, 10);
        int i = 20;
        int j = 8;
        int k = 16;
        int l = 4;
        this.minecartParts[0].addBox(-i / 2, -k / 2, -1.0F, i, k, 2, 0.0F);
        this.minecartParts[0].setPos(0.0F, l, 0.0F);
        this.minecartParts[5].addBox(-i / 2 + 1, -k / 2 + 1, -1.0F, i - 2, k - 2, 1, 0.0F);
        this.minecartParts[5].setPos(0.0F, l, 0.0F);
        this.minecartParts[1].addBox(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
        this.minecartParts[1].setPos(-i / 2 + 1, l, 0.0F);
        this.minecartParts[2].addBox(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
        this.minecartParts[2].setPos(i / 2 - 1, l, 0.0F);
        this.minecartParts[3].addBox(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
        this.minecartParts[3].setPos(0.0F, l, -k / 2 + 1);
        this.minecartParts[4].addBox(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
        this.minecartParts[4].setPos(0.0F, l, k / 2 - 1);
        this.minecartParts[0].rotationX = (float) (Math.PI / 2);
        this.minecartParts[1].rotationY = (float) (Math.PI * 3.0 / 2.0);
        this.minecartParts[2].rotationY = (float) (Math.PI / 2);
        this.minecartParts[3].rotationY = (float) Math.PI;
        this.minecartParts[5].rotationX = (float) (-Math.PI / 2);
    }

    @Override
    public void render(Entity entity, float walkAnimationProgress, float walkAnimationSpeed, float bob, float yaw, float pitch, float scale) {
        this.minecartParts[5].y = 4.0F - bob;

        for (int i = 0; i < 6; i++) {
            this.minecartParts[i].render(scale);
        }
    }
}
