package com.gmail.necnionch.myplugin.cestagegenerator.bukkit;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.commands.MainCommand;
import com.gmail.necnionch.myplugin.functionforge.bukkit.FunctionForgeFeatures;
import com.gmail.necnionch.myplugin.functionforge.bukkit.feature.Feature;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

@SuppressWarnings({"UnstableApiUsage", "unused"})
public class StageGeneratorBootstrap implements PluginBootstrap {

    private final MainCommand mainCommand = new MainCommand(null);

    @Override
    public void bootstrap(BootstrapContext context) {
        FunctionForgeFeatures.register(new Feature(context.getPluginMeta(), "gamestage") {
            @Override
            public void registerCommands(LiteralArgumentBuilder<CommandSourceStack> builder) {
                mainCommand.register(builder);
            }

            @Override
            public void onEnable() {
                super.onEnable();
                mainCommand.onEnable();
            }
        });
    }

    @Override
    public @NonNull JavaPlugin createPlugin(@NonNull PluginProviderContext context) {
        return new StageGeneratorPlugin(mainCommand);
    }

}
