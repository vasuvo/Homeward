package io.vasuvo.homeward;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Runs the countdown before a /home or /spawn teleport. One countdown per player at a time; moving,
 * taking damage, dying or leaving cancels it.
 */
final class Warmups implements Listener {

    private record Pending(BukkitTask task, Location origin) {
    }

    private final HomewardPlugin plugin;
    private final Map<UUID, Pending> pending = new HashMap<>();

    Warmups(HomewardPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Starts a countdown, then teleports the player to wherever {@code destination} points at that
     * moment. {@code destination} returns null when there is nowhere to go; {@code missingMessage}
     * is shown then.
     */
    void start(Player player, String placeName, Supplier<Location> destination, Component missingMessage) {
        if (pending.containsKey(player.getUniqueId())) {
            player.sendMessage(Component.text("You are already teleporting.", NamedTextColor.RED));
            return;
        }
        if (destination.get() == null) {
            player.sendMessage(missingMessage);
            return;
        }

        int seconds = plugin.warmupSeconds();
        if (seconds <= 0) {
            teleport(player, placeName, destination, missingMessage);
            return;
        }

        Location origin = player.getLocation().clone();
        int[] remaining = {seconds};
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (remaining[0] <= 0) {
                cancelTask(player);
                teleport(player, placeName, destination, missingMessage);
                return;
            }
            player.sendActionBar(Component.text("Teleporting to " + placeName + " in " + remaining[0]
                    + "... don't move", NamedTextColor.YELLOW));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.0f);
            remaining[0]--;
        }, 0L, 20L);
        pending.put(player.getUniqueId(), new Pending(task, origin));
    }

    private void teleport(Player player, String placeName, Supplier<Location> destination, Component missingMessage) {
        // Looked up again: a bed can be broken during the countdown.
        Location target = destination.get();
        if (target == null) {
            player.sendMessage(missingMessage);
            return;
        }
        player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.COMMAND).thenAccept(ok -> {
            if (ok) {
                player.sendActionBar(Component.text("Teleported to " + placeName + ".", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.2f);
            } else {
                player.sendMessage(Component.text("The teleport was blocked.", NamedTextColor.RED));
            }
        });
    }

    /** Stops the countdown task, if any. Returns whether there was one. */
    private boolean cancelTask(Player player) {
        Pending p = pending.remove(player.getUniqueId());
        if (p == null) {
            return false;
        }
        p.task().cancel();
        return true;
    }

    private void cancel(Player player, String reason) {
        if (cancelTask(player)) {
            player.sendActionBar(Component.text("Teleport cancelled: " + reason + ".", NamedTextColor.RED));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
        }
    }

    void cancelAll() {
        pending.values().forEach(p -> p.task().cancel());
        pending.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Pending p = pending.get(event.getPlayer().getUniqueId());
        if (p == null) {
            return;
        }
        Location to = event.getTo();
        if (!to.getWorld().equals(p.origin().getWorld())
                || MoveCheck.movedTooFar(p.origin().getX(), p.origin().getY(), p.origin().getZ(),
                        to.getX(), to.getY(), to.getZ(), plugin.moveTolerance())) {
            cancel(event.getPlayer(), "you moved");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            cancel(player, "you took damage");
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        cancelTask(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelTask(event.getPlayer());
    }
}
