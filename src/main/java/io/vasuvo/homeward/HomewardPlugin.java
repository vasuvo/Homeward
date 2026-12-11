package io.vasuvo.homeward;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** /home goes to the player's bed or respawn anchor, /spawn to the world spawn, both after a countdown. */
public final class HomewardPlugin extends JavaPlugin {

    private static final Component NO_BED = Component.text(
            "You have no bed or charged respawn anchor. Sleep in a bed to set your home.", NamedTextColor.RED);
    private static final Component NO_SPAWN = Component.text(
            "The world spawn could not be found.", NamedTextColor.RED);

    private Warmups warmups;
    private int warmupSeconds;
    private double moveTolerance;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        warmupSeconds = Math.max(0, getConfig().getInt("warmup-seconds", 3));
        moveTolerance = Math.max(0.0, getConfig().getDouble("move-tolerance", 0.5));

        warmups = new Warmups(this);
        getServer().getPluginManager().registerEvents(warmups, this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands registrar = event.registrar();
            registrar.register(playerCommand("home", "homeward.home", this::home),
                    "Teleport to your bed or respawn anchor", List.of());
            registrar.register(playerCommand("spawn", "homeward.spawn", this::spawn),
                    "Teleport to the world spawn", List.of());
        });

        getLogger().info("Countdown " + warmupSeconds + " s, move tolerance " + moveTolerance + " blocks.");
    }

    @Override
    public void onDisable() {
        if (warmups != null) {
            warmups.cancelAll();
        }
    }

    int warmupSeconds() {
        return warmupSeconds;
    }

    double moveTolerance() {
        return moveTolerance;
    }

    private void home(Player player) {
        // Null when there is no bed/anchor, or it is broken, blocked or out of charge.
        warmups.start(player, "your bed", player::getRespawnLocation, NO_BED);
    }

    private void spawn(Player player) {
        warmups.start(player, "spawn", () -> {
            var world = getServer().getRespawnWorld();
            // Same target modern-essentials' /spawn used.
            return world == null ? null : world.getSpawnLocation();
        }, NO_SPAWN);
    }

    private static LiteralCommandNode<CommandSourceStack> playerCommand(
            String name, String permission, Consumer<Player> action) {
        return Commands.literal(name)
                .requires(src -> src.getExecutor() instanceof Player && src.getSender().hasPermission(permission))
                .executes(ctx -> {
                    action.accept((Player) ctx.getSource().getExecutor());
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }
}
