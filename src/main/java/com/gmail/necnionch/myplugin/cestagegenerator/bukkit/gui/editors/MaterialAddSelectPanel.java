package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.MaterialList;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.Panel;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.PanelItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class MaterialAddSelectPanel extends Panel {

    private final List<Material> materials;
    private final MaterialList materialList;

    public MaterialAddSelectPanel(Player player, List<Material> materials, MaterialList materialList) {
        super(player, Math.clamp((int) Math.ceil(materials.size() / 9d) * 9L, 9, 54), Component.text("追加するブロックを選択", NamedTextColor.DARK_PURPLE), null);
        this.materials = materials;
        this.materialList = materialList;
        setOpenParentWhenClosing(true);
    }

    @Override
    public PanelItem[] build() {
        PanelItem[] slots = new PanelItem[getSize()];

        for (int i = 0; i < Math.min(materials.size(), getSize()); i++) {
            Material material = materials.get(i);
            slots[i] = PanelItem.createItem(Material.AIR, null)
                    .setItemBuilder((p) -> {
                        boolean selected = materialList.contains(material);
                        Component label = Component
                                .text(material.getKey().getKey())
                                .color((selected) ? NamedTextColor.YELLOW : NamedTextColor.GRAY);

                        ItemStack itemStack = PanelItem.createItem(material, label).getItemStack();
                        if (selected)
                            itemStack.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);

                        return itemStack;
                    })
                    .setClickListener((e, p) -> {
                        if (ClickType.LEFT.equals(e.getClick())) {
                            if (!materialList.remove(material)) {
                                materialList.add(material);
                            }
                            this.update();
                        }
                    });
        }
        return slots;
    }

}
