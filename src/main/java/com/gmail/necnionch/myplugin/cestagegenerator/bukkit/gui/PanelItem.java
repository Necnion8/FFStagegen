package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class PanelItem {

    private ItemStack item;
    private ClickEventListener clickListener = (e, p) -> {};
    private ItemBuilder itemBuilder = (p) -> item;


    public PanelItem(ItemStack item) {
        this.item = item;
    }

    public ItemStack getItemStack() {
        return item;
    }

    public PanelItem setClickListener(ClickEventListener clickListener) {
        this.clickListener = clickListener;
        return this;
    }

    public PanelItem setItemBuilder(ItemBuilder itemBuilder) {
        this.itemBuilder = itemBuilder;
        return this;
    }

    public ClickEventListener getClickListener() {
        return clickListener;
    }

    public ItemBuilder getItemBuilder() {
        return itemBuilder;
    }

    public PanelItem clone() {
        PanelItem item = new PanelItem(this.item.clone());
        item.setClickListener(clickListener);
        item.setItemBuilder(itemBuilder);
        return item;
    }



    public interface ClickEventListener {
        void click(InventoryClickEvent event, Player player);
    }

    public interface ItemBuilder {
        ItemStack build(Player player);
    }

    public static PanelItem createItem(Material material, @Nullable Component name, List<Component> loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) {
                name = Component.empty().decoration(TextDecoration.ITALIC, false).append(name);
            }
            meta.displayName(name);
            meta.lore(loreLines.stream().map(c ->
                    Component.empty().decoration(TextDecoration.ITALIC, false).append(c)
            ).toList());
            meta.addItemFlags(ItemFlag.values());
            if (name == null && loreLines.isEmpty())
                meta.setHideTooltip(true);
            item.setItemMeta(meta);
        }
        return new PanelItem(item);
    }

    public static PanelItem createItem(Material material, @Nullable Component name) {
        return createItem(material, name, Collections.emptyList());
    }

    public static PanelItem createBlankItem() {
        return createItem(Material.BLACK_STAINED_GLASS_PANE, null);
    }

}
