package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.Game;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.Panel;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.PanelItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

public class StageEditPanel extends Panel {

    private final Game game;
    private final World world;
    private final String stageName;

    private boolean saving;

    public StageEditPanel(Player player, Game game, World world, String stageName) {
        super(player, 27, Component.text("ステージ編集: " + stageName, NamedTextColor.DARK_RED));
        this.game = game;
        this.world = world;
        this.stageName = stageName;
    }

    @Override
    public PanelItem[] build() {
        PanelItem[] slots = new PanelItem[getSize()];

        slots[9+2-1] = PanelItem.createItem(Material.AIR, null)
                .setItemBuilder((p) -> {
                    if (saving)
                        return PanelItem.createItem(Material.ANVIL, Component.text("保存中･･･", NamedTextColor.RED, TextDecoration.ITALIC)).getItemStack();
                    return PanelItem.createItem(Material.ANVIL, Component.text("ワールドを保存", NamedTextColor.GOLD)).getItemStack();
                })
                .setClickListener((e, p) -> {
                    if (saving)
                        return;

                    saving = true;
                    this.update();
                    // saving animation
                    game.saveWorld();

                    // world.save() って非同期？ 少し遅延を入れる
                    Bukkit.getScheduler().runTaskLater(game.getManager().getPlugin(), () -> game.backupWorld(stageName).whenComplete((v, ex) -> {
                        saving = false;
                        this.update();

                        if (ex != null) {
                            getPlayer().sendMessage(Component.text("ステージをバックアップできませんでした", NamedTextColor.RED));
                        } else {
                            getPlayer().sendMessage(Component.text("ステージ " + stageName + " を保存しました", NamedTextColor.WHITE));
                        }
                    }), 2);
                });

        slots[9+5-1] = PanelItem.createItem(Material.END_CRYSTAL, Component.text("ゲーム編集画面に戻る", NamedTextColor.GOLD))
                .setClickListener((e, p) -> Optional.ofNullable(getBackPanel()).ifPresent(Panel::open));

        slots[9+6-1] = PanelItem.createItem(Material.RED_BED, Component.text("ワールドに移動", NamedTextColor.GOLD), List.of(
                        Component.text("クリック: 初期スポーン地点にテレポート", NamedTextColor.GRAY),
                        Component.text("S+クリック: 現在地を初期スポーン地点に設定", NamedTextColor.GRAY)
                ))
                .setClickListener((e, p) -> {
                    if (ClickType.LEFT.equals(e.getClick())) {
                        // teleport
                        Location loc = world.getSpawnLocation();
                        getPlayer().teleport(loc.clone().add(.5, 0, .5));
                        if (Material.AIR.equals(loc.add(0, -1, 0).getBlock().getType())) {
                            if (GameMode.SURVIVAL.equals(getPlayer().getGameMode()))
                                getPlayer().setGameMode(GameMode.CREATIVE);
                            getPlayer().setFlying(true);
                            getPlayer().setAllowFlight(true);
                        }

                    } else if (ClickType.SHIFT_LEFT.equals(e.getClick())) {
                        // set location
                        if (getPlayer().getWorld().equals(world)) {
                            Location loc = getPlayer().getLocation();
                            world.setSpawnLocation(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                            getPlayer().sendMessage(Component.text("初期スポーン地点を設定しました", NamedTextColor.GOLD));
                        }
                    }
                });

        slots[9+8-1] = PanelItem.createItem(Material.OAK_DOOR, Component.text("ワールドを閉じる", NamedTextColor.RED), List.of(
                Component.text("保存されてないデータは失われます！", NamedTextColor.DARK_RED, TextDecoration.ITALIC)
        ))
                .setClickListener((e, p) -> {
                    if (ClickType.LEFT.equals(e.getClick())) {
                        try {
                            game.unloadWorld();
                            game.cleanOpenedWorld();

                        } catch (Throwable ex) {
                            game.getLogger().log(Level.WARNING, "Failed to unload game: " + game.getName(), ex);

                        } finally {
                            Optional.ofNullable(getBackPanel()).ifPresent(panel ->
                                    Bukkit.getScheduler().runTaskLater(game.getManager().getPlugin(), (Runnable) panel::open, 2));
                        }
                    }
                });
        return slots;
    }

}
