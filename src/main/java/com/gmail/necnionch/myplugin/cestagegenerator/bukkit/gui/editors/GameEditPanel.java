package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.ExplosionBreakingMode;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.Game;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.GameSetting;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.MaterialList;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.Panel;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.PanelItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GameEditPanel extends Panel {

    private final Game game;

    public GameEditPanel(Player player, Game game) {
        super(player, 27, Component.text("ゲーム: " + game.getName()));
        this.game = game;
    }

    public GameSetting getSetting() {
        return game.getSetting();
    }


    @Override
    public PanelItem[] build() {
        PanelItem[] slots = new PanelItem[getSize()];

        ExplosionBreakingMode mode = getSetting().getExplosionBreakingMode();
        MaterialList breakList = getSetting().getBreaksList();
        MaterialList.Action breakAction = breakList.getAction();

        slots[9+2-1] = PanelItem.createItem(Material.AIR, null).setItemBuilder((p) -> {
            TextComponent.Builder label = Component.text()
                    .append(Component.text(MaterialList.Action.ALLOW.equals(breakAction) ? "破壊可能" : "破壊不可能", NamedTextColor.GOLD))
                    .append(Component.text(" - ", NamedTextColor.GRAY));

            if (breakList.isEmpty()) {
                label.append(Component.text("なし", NamedTextColor.WHITE));
            } else {
                label.append(Component.text(breakList.size() + " ブロック", NamedTextColor.YELLOW));
            }
            return PanelItem.createItem(Material.IRON_PICKAXE, label.build(), List.of(
                    Component.text("左クリック: 一覧の表示", NamedTextColor.GRAY),
                    Component.text("右クリック: リストモードの切り替え", NamedTextColor.GRAY),
                    Component.text("S+左クリック: ブロックID検索で追加", NamedTextColor.GRAY)
            )).getItemStack();

        }).setClickListener((e, p) -> {
            Component title = Component.text(MaterialList.Action.ALLOW.equals(breakAction) ? "破壊可能ブロック" : "破壊不可能ブロック", NamedTextColor.DARK_RED);
            if (ClickType.LEFT.equals(e.getClick())) {
                new MaterialSelectPanel(p, breakList, title).open(this);

            } else if (ClickType.SHIFT_LEFT.equals(e.getClick())) {
                new MaterialSelector(title, breakList).open();

            } else if (ClickType.RIGHT.equals(e.getClick())) {
                if (MaterialList.Action.ALLOW.equals(breakAction)) {
                    breakList.setAction(MaterialList.Action.DENY);
                } else {
                    breakList.setAction(MaterialList.Action.ALLOW);
                }
                this.update();
            }
        });

        MaterialList placeList = getSetting().getPlacesList();
        MaterialList.Action placeAction = placeList.getAction();
        slots[9+3-1] = PanelItem.createItem(Material.AIR, null).setItemBuilder((p) -> {
            TextComponent.Builder label = Component.text()
                    .append(Component.text(MaterialList.Action.ALLOW.equals(placeAction) ? "破壊可能" : "破壊不可能", NamedTextColor.GOLD))
                    .append(Component.text(" - ", NamedTextColor.GRAY));

            if (placeList.isEmpty()) {
                label.append(Component.text("なし", NamedTextColor.WHITE));
            } else {
                label.append(Component.text(placeList.size() + " ブロック", NamedTextColor.YELLOW));
            }
            return PanelItem.createItem(Material.NETHER_STAR, label.build(), List.of(
                    Component.text("左クリック: 一覧の表示", NamedTextColor.GRAY),
                    Component.text("右クリック: リストモードの切り替え", NamedTextColor.GRAY),
                    Component.text("S+左クリック: ブロックID検索で追加", NamedTextColor.GRAY)
            )).getItemStack();

        }).setClickListener((e, p) -> {
            Component title = Component.text(MaterialList.Action.ALLOW.equals(placeAction) ? "設置可能ブロック" : "設置不可能ブロック", NamedTextColor.DARK_RED);

            if (ClickType.LEFT.equals(e.getClick())) {
                new MaterialSelectPanel(p, placeList, title).open(this);

            } else if (ClickType.SHIFT_LEFT.equals(e.getClick())) {
                new MaterialSelector(title, placeList).open();

            } else if (ClickType.RIGHT.equals(e.getClick())) {
                if (MaterialList.Action.ALLOW.equals(placeAction)) {
                    placeList.setAction(MaterialList.Action.DENY);
                } else {
                    placeList.setAction(MaterialList.Action.ALLOW);
                }
                this.update();
            }
        });

        slots[9+5-1] = PanelItem.createItem(Material.AIR, null).setItemBuilder((p) -> {
            if (game.getCurrentStageConfig() != null) {
                return PanelItem.createItem(
                        Material.GOLDEN_SHOVEL, Component.text()
                                .append(Component.text("ステージ編集: ", NamedTextColor.YELLOW))
                                .append(Component.text(game.getCurrentStageConfig().getStageName(), NamedTextColor.GOLD))
                                .build()
                ).getItemStack();
            } else {
                return PanelItem.createItem(
                        Material.GRASS_BLOCK, Component.text("ステージ一覧", NamedTextColor.YELLOW)
                ).getItemStack();
            }
        }).setClickListener((e, p) -> {
            if (ClickType.LEFT.equals(e.getClick())) {
                if (game.getCurrentStageConfig() != null) {
                    // open stage edit
                    if (game.getWorld() != null)
                        new StageEditPanel(getPlayer(), game, game.getWorld(), game.getCurrentStageConfig().getStageName()).open(this);
                } else {
                    // open list
                    new StageListPanel(getPlayer(), game).open(this);
                }
            }
        });

        slots[9+8-1] = PanelItem.createItem(Material.AIR, null).setItemBuilder(p ->
            PanelItem.createItem(
                    Material.TNT,
                    Component.text()
                            .append(Component.text("爆破破壊モード: ", NamedTextColor.GOLD))
                            .append(Component.text(mode.getLocalizedName(), NamedTextColor.YELLOW))
                            .build(),
                    List.of(
                            Component.text("左クリック: 切り替え", NamedTextColor.GRAY)
                    )
            ).getItemStack()

        ).setClickListener((e, p) -> {
            if (ClickType.LEFT.equals(e.getClick())) {
                ExplosionBreakingMode[] modes = ExplosionBreakingMode.values();
                int index = Arrays.asList(modes).indexOf(mode) + 1;
                if (index >= modes.length)
                    index = 0;
                getSetting().setExplosionBreakingMode(modes[index]);
                this.update();
            }
        });

        return slots;
    }

    private List<Material> findMaterials(@Nullable Pattern regex, String find) {
        return Stream.of(Material.values())
                .filter(Material::isBlock)
                .filter(Material::isItem)
                .filter(m -> !m.isLegacy())
                .filter(m -> {
                    String id = m.getKey().getKey();
                    if (regex != null) {
                        return regex.matcher(id).find();
                    } else {
                        return id.contains(find.toLowerCase(Locale.ROOT));
                    }
                })
                .sorted((o1, o2) -> o1.name().compareToIgnoreCase(o2.name()))
                .collect(Collectors.toList());
    }

    @Override
    public void onEvent(InventoryCloseEvent event) {
        if (event.getInventory().equals(getInventory())) {
            game.saveSettings();
        }
    }


    private class MaterialSelector {

        private final Component title;
        private final MaterialList materialList;
        private List<Material> finds;

        public MaterialSelector(Component title, MaterialList materialList) {
            this.title = title;
            this.materialList = materialList;
        }

        public void open() {
            new AnvilGUI.Builder()
                    .plugin(OWNER)
                    .title("ブロックを検索")
                    .text("")
                    .onClose((p2) -> Bukkit.getScheduler().runTask(OWNER, () -> {
                        if (finds == null || finds.isEmpty()) {
                            getPlayer().sendMessage(Component.text("指定されたIDにマッチするブロックが見つかりませんでした", NamedTextColor.RED));
                            GameEditPanel.this.open();
                        } else {
                            new MaterialAddSelectPanel(getPlayer(), finds, materialList)
                                    .open(new MaterialSelectPanel(getPlayer(), materialList, title).setBackPanel(GameEditPanel.this));
                        }
                    }))
                    .onClick((slot, state) -> {
                        if (AnvilGUI.Slot.OUTPUT == slot) {
                            String text = state.getText();
                            if (!text.isEmpty()) {
                                Pattern rex;
                                try {
                                    rex = Pattern.compile(text);
                                } catch (PatternSyntaxException ignored) {
                                    rex = null;
                                }
                                finds = findMaterials(rex, text);
                                return Collections.singletonList(AnvilGUI.ResponseAction.close());
                            }
                        }
                        return Collections.emptyList();
                    })
                    .open(getPlayer());
        }
    }
}
