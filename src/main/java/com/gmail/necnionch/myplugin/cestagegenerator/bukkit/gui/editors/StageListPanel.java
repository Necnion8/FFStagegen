package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.Game;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.Panel;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.PanelItem;
import com.google.common.collect.Lists;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;

public class StageListPanel extends Panel {

    private final Game game;

    public StageListPanel(Player player, Game game) {
        super(player, 54, Component.text("ステージ一覧", NamedTextColor.DARK_RED));
        this.game = game;
        setOpenParentWhenClosing(true);
    }

    @Override
    public PanelItem[] build() {
        PanelItem[] slots = new PanelItem[getSize()];
        int index = 0;
        if (game.stageNames().size() < getSize()) {
            slots[index++] = PanelItem.createItem(Material.AIR, Component.empty())
                    .setItemBuilder((p) -> {
                        if (game.getWorld() != null) {
                            return PanelItem.createItem(Material.PAPER, Component.text("新規作成", NamedTextColor.DARK_RED).decorate(TextDecoration.ITALIC)).getItemStack();
                        } else {
                            return PanelItem.createItem(Material.PAPER, Component.text("新規作成", NamedTextColor.GOLD)).getItemStack();
                        }
                    })
                    .setClickListener((e, p) -> {
                        if (ClickType.LEFT.equals(e.getClick())) {
                            if (game.getWorld() != null) {
                                getPlayer().sendMessage(Component.text("他のステージがロードされているため、ステージを作成できません", NamedTextColor.RED));
                            } else {
                                new NameInput().open();
                            }
                        }
                    });
        }

        for (int idx = 0; idx < Math.min(getSize() - index, game.stageNames().size()); idx++) {
            String stageName = game.stageNames().get(idx);
            slots[index + idx] = PanelItem.createItem(Material.GRASS_BLOCK, Component.text(stageName, NamedTextColor.YELLOW), Lists.newArrayList(
                            Component.text("左クリック: ワールドをロード", NamedTextColor.GRAY),
                            Component.text("S+右クリック: ワールドを完全削除", NamedTextColor.GRAY)
                    ))
                    .setClickListener((e, p) -> {
                        if (ClickType.SHIFT_RIGHT.equals(e.getClick())) {
                            new DeleteConfirm(stageName).open(this);
                        } else if (ClickType.LEFT.equals(e.getClick())) {
                            if (game.getWorld() != null) {
                                getPlayer().sendMessage(Component.text("他のステージがロードされているため、ステージをロードできません", NamedTextColor.RED));
                            } else if (game.stageNames().contains(stageName)) {
                                destroy(true);
                                loadStage(stageName);
                            }
                        }
                    });
        }

        return slots;
    }

    private void deleteStage(String name) {
        game.stageNames().remove(name);
        game.saveSettings();
        getPlayer().sendMessage(Component.text("ステージ " + name + " を削除しました", NamedTextColor.GOLD));
        try {
            game.deleteWorldBackup(name).whenComplete((v, e) -> {
                if (e != null) {
                    getPlayer().sendMessage(Component.text("バックアップファイルを処理できませんでした", NamedTextColor.RED));
                }
            });
        } catch (IllegalStateException ex) {
            game.getLogger().log(Level.WARNING, "Failed to delete stage: " + name, ex);
            getPlayer().sendMessage(Component.text("バックアップファイルを削除できませんでした", NamedTextColor.RED));
        }
    }

    private void loadStage(String name) {
        getPlayer().sendMessage(Component.text("ステージ " + name + " をロード中･･･", NamedTextColor.WHITE));
        long startAt = System.currentTimeMillis();

        try {
            game.cleanOpenedWorld().whenComplete((v, e) -> {
                try {
                    game.restoreWorld(name).whenComplete((v2, e2) -> {
                        if (e2 != null) {
                            getPlayer().sendMessage(Component.text("ファイルを処理できませんでした", NamedTextColor.RED));
                        } else {
                            World world = game.loadWorld(false);
                            if (world == null) {
                                getPlayer().sendMessage(Component.text("ワールドをロードできませんでした", NamedTextColor.RED));
                                return;
                            }
                            long delay = System.currentTimeMillis() - startAt;

                            Location loc = world.getSpawnLocation();
                            getPlayer().teleport(loc.add(.5, 0, .5));
                            getPlayer().sendMessage(Component.text("完了 (" + delay + "ms)", NamedTextColor.WHITE));

                            if (Material.AIR.equals(loc.add(0, -1, 0).getBlock().getType())) {
                                if (GameMode.SURVIVAL.equals(getPlayer().getGameMode()))
                                    getPlayer().setGameMode(GameMode.CREATIVE);
                                getPlayer().setFlying(true);
                                getPlayer().setAllowFlight(true);
                            }

                        }
                    });
                } catch (Throwable ex) {
                    game.getLogger().log(Level.WARNING, "Failed to restore world: " + name, ex);
                    getPlayer().sendMessage(Component.text("ファイルを処理できませんでした", NamedTextColor.RED));
                }
            });
        } catch (IllegalStateException e) {
            getPlayer().sendMessage(Component.text("ファイルを処理できませんでした", NamedTextColor.RED));
        }
    }

    private void createNewStage(String name) {
        getPlayer().sendMessage(Component.text("新規ステージを生成中･･･", NamedTextColor.WHITE));
        long startAt = System.currentTimeMillis();

        try {
            game.cleanOpenedWorld().whenComplete((v, e) -> {
                World world = game.loadWorld(true);
                if (world == null)
                    return;

                Objects.requireNonNull(game.getCurrentStageConfig()).setStageName(name);
                game.getCurrentStageConfig().save();

                game.stageNames().add(name.toLowerCase(Locale.ROOT));
                game.saveSettings();

                // World.save が非同期？ 少し遅延を入れる
                Bukkit.getScheduler().runTaskLater(game.getManager().getPlugin(), () -> {
                    try {
                        game.backupWorld(name.toLowerCase(Locale.ROOT));
                    } catch (Throwable ex) {
                        game.getLogger().log(Level.WARNING, "Failed to backup stage: " + name, ex);
                    }
                }, 2);

                Location loc = world.getSpawnLocation();
                getPlayer().teleport(loc.add(.5, 0, .5));
                getPlayer().sendMessage(Component.text("完了 (" + (System.currentTimeMillis() - startAt) + "ms)", NamedTextColor.WHITE));

                if (Material.AIR.equals(loc.add(0, -1, 0).getBlock().getType())) {
                    if (GameMode.SURVIVAL.equals(getPlayer().getGameMode()))
                        getPlayer().setGameMode(GameMode.CREATIVE);
                    getPlayer().setFlying(true);
                    getPlayer().setAllowFlight(true);
                }

            });
        } catch (IllegalStateException e) {
            game.getLogger().log(Level.WARNING, "Failed to create stage: " + name, e);
            getPlayer().sendMessage(Component.text("ファイルを処理できませんでした", NamedTextColor.RED));
        }
    }

    private class NameInput {

        private String name;

        public void open() {
            new AnvilGUI.Builder()
                    .plugin(OWNER)
                    .title("新しいステージ名を入力してください")
                    .text("")
                    .onClose((p) -> Bukkit.getScheduler().runTask(OWNER, () -> {
                        if (game.getWorld() != null) {
                            getPlayer().sendMessage(Component.text("他のステージがロードされているため、ステージを作成できません", NamedTextColor.RED));
                            Optional.ofNullable(StageListPanel.this.getBackPanel()).ifPresent(Panel::open);
                        } else if (name == null || name.isEmpty()) {
                            StageListPanel.this.open();
                        } else if (game.stageNames().contains(name.toLowerCase(Locale.ROOT))) {
                            getPlayer().sendMessage(Component.text("ステージ " + name.toLowerCase(Locale.ROOT) + " は既に存在します", NamedTextColor.RED));
                            StageListPanel.this.open();
                        } else {
                            destroy(true);
                            createNewStage(name);
                        }
                    }))
                    .onClick((slot, state) -> {
                        if (AnvilGUI.Slot.OUTPUT == slot) {
                            this.name = state.getText();
                            return Collections.singletonList(AnvilGUI.ResponseAction.close());
                        }
                        return Collections.emptyList();
                    })
                    .open(getPlayer());
        }
    }

    private class DeleteConfirm extends Panel {

        private final String stageName;

        public DeleteConfirm(String stageName) {
            super(StageListPanel.this.getPlayer(), 27, Component.text("ステージ " + stageName + " の削除", NamedTextColor.DARK_RED));
            this.stageName = stageName;
        }

        @Override
        public PanelItem[] build() {
            PanelItem[] slots = new PanelItem[getSize()];

            slots[9 + 4 - 1] = PanelItem.createItem(Material.RED_STAINED_GLASS_PANE, Component.text("キャンセル", NamedTextColor.WHITE))
                    .setClickListener((e, p) -> StageListPanel.this.open());
            slots[9 + 6 - 1] = PanelItem.createItem(Material.LIME_STAINED_GLASS_PANE, Component.text("削除", NamedTextColor.RED))
                    .setClickListener((e, p) -> {
                        deleteStage(stageName);
                        StageListPanel.this.open();
                    });
            return slots;
        }
    }

}
