package com.csdprbsmc.essentials;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import java.util.*;

public final class CreepyPastaManager implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey powerKey;
    private final NamespacedKey targetKey;
    private final Set<UUID> active = new HashSet<>();
    private final Set<UUID> disappeared = new HashSet<>();
    private final Map<UUID, GameMode> previousModes = new HashMap<>();
    private final Map<UUID, ItemStack[]> savedHotbars = new HashMap<>();
    private final Map<UUID, Map<Integer, UUID>> targets = new HashMap<>();
    private static final String MENU = "§0§lCREEPYPASTA // CONTROLE";
    private static final String TARGETS = "§0§lESCOLHER VÍTIMA";

    public CreepyPastaManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.powerKey = new NamespacedKey(plugin, "creepy_power");
        this.targetKey = new NamespacedKey(plugin, "creepy_target");
    }
    private boolean owner(Player p) {
        String configured = plugin.getConfig().getString("creepypasta.owner", ".Spiderzinpvp");
        String uuid = plugin.getConfig().getString("creepypasta.owner-uuid", "");
        return p.getName().equalsIgnoreCase(configured) || (!uuid.isBlank() && p.getUniqueId().toString().equals(uuid));
    }
    public boolean isActive(Player p) { return active.contains(p.getUniqueId()); }
    public void openControl(Player p) {
        if (!owner(p)) return;
        Inventory inv = Bukkit.createInventory(null, 27, MENU);
        inv.setItem(11, button(Material.NETHER_STAR, "§a§lATIVAR CREEPYPASTA", "toggle"));
        inv.setItem(13, button(Material.ENDER_EYE, "§c§lDESATIVAR CREEPYPASTA", "toggleoff"));
        inv.setItem(15, button(Material.PAPER, "§7Status: " + (isActive(p) ? "§aATIVO" : "§cDESATIVADO"), "status"));
        inv.setItem(22, button(Material.BARRIER, "§cFechar", "close"));
        p.openInventory(inv);
    }
    private ItemStack button(Material material, String name, String action) {
        ItemStack it = new ItemStack(material); ItemMeta m = it.getItemMeta();
        m.setDisplayName(name); m.getPersistentDataContainer().set(powerKey, PersistentDataType.STRING, action);
        it.setItemMeta(m); return it;
    }
    private ItemStack power(Material material, String name, String action) {
        ItemStack it = button(material, name, action);
        ItemMeta m=it.getItemMeta(); m.setLore(List.of("§8Poder da entidade")); it.setItemMeta(m); return it;
    }
    private void activate(Player p) {
        if (!owner(p) || isActive(p)) return;
        active.add(p.getUniqueId());
        Bukkit.broadcastMessage("§8§o" + p.getName() + " saiu do jogo.");
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.hidePlayer(plugin, p);
        p.setInvulnerable(true);
        ItemStack[] oldHotbar = new ItemStack[5];
        for (int i=0;i<5;i++) { ItemStack old=p.getInventory().getItem(i); oldHotbar[i]=old==null?null:old.clone(); }
        savedHotbars.put(p.getUniqueId(), oldHotbar);
        p.getInventory().setItem(0, power(Material.ENDER_EYE, "§5§lDESAPARECER", "vanish"));
        p.getInventory().setItem(1, power(Material.NETHER_STAR, "§d§lREAPARECER", "reappear"));
        p.getInventory().setItem(2, power(Material.PLAYER_HEAD, "§c§lASSUSTAR JOGADOR", "scare"));
        p.getInventory().setItem(3, power(Material.SOUL_LANTERN, "§8§lSUSSURRO", "whisper"));
        p.getInventory().setItem(4, power(Material.CLOCK, "§7§lRASTRO", "trail"));
        p.updateInventory();
        p.sendMessage("§5Você assumiu a identidade da entidade. Use os poderes na hotbar.");
    }
    private void deactivate(Player p) {
        if (!active.remove(p.getUniqueId())) return;
        disappeared.remove(p.getUniqueId());
        p.setInvulnerable(false);
        GameMode old = previousModes.remove(p.getUniqueId());
        if (old != null) p.setGameMode(old);
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.showPlayer(plugin, p);
        ItemStack[] oldHotbar=savedHotbars.remove(p.getUniqueId());
        if(oldHotbar!=null) for(int i=0;i<5;i++) p.getInventory().setItem(i,oldHotbar[i]);
        p.updateInventory();
        Bukkit.broadcastMessage("§8§o" + p.getName() + " entrou no jogo.");
        p.sendMessage("§aSua identidade normal foi restaurada.");
    }
    private void vanish(Player p) {
        if (!disappeared.add(p.getUniqueId())) return;
        previousModes.put(p.getUniqueId(), p.getGameMode());
        p.setGameMode(GameMode.SPECTATOR);
        p.getWorld().spawnParticle(Particle.SOUL, p.getLocation().add(0,1,0), 45, .6,.8,.6,.03);
        p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, .5f);
    }
    private void reappear(Player p) {
        if (!disappeared.remove(p.getUniqueId())) return;
        GameMode old=previousModes.remove(p.getUniqueId());
        p.setGameMode(old==null?GameMode.SURVIVAL:old);
        p.getWorld().spawnParticle(Particle.SMOKE, p.getLocation().add(0,1,0), 55, .5,.8,.5,.04);
        p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_EMERGE, 1f, .6f);
    }
    private void openTargets(Player p) {
        Inventory inv=Bukkit.createInventory(null,54,TARGETS);
        Map<Integer,UUID> map=new HashMap<>(); int slot=0;
        for(Player target:Bukkit.getOnlinePlayers()) {
            if(target.equals(p) || active.contains(target.getUniqueId())) continue;
            ItemStack head=new ItemStack(Material.PLAYER_HEAD);
            ItemMeta meta=head.getItemMeta(); meta.setDisplayName("§c"+target.getName());
            meta.getPersistentDataContainer().set(targetKey,PersistentDataType.STRING,target.getUniqueId().toString());
            head.setItemMeta(meta); inv.setItem(slot,head); map.put(slot,target.getUniqueId()); slot++;
            if(slot>=45) break;
        }
        inv.setItem(49,button(Material.BARRIER,"§cVoltar","back"));
        targets.put(p.getUniqueId(),map); p.openInventory(inv);
    }
    private void scare(Player caster, Player target) {
        Location at=target.getLocation();
        target.playSound(at,Sound.ENTITY_WARDEN_HEARTBEAT,1f,.55f);
        target.playSound(at,Sound.ENTITY_CREEPER_PRIMED,.8f,.65f);
        target.spawnParticle(Particle.SOUL,at.clone().add(0,1,0),90,.8,1,.8,.06);
        target.sendTitle("§4§l...", "§8§oVocê não está sozinho.", 5, 45, 15);
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.DARKNESS,60,0,false,false,false));
        caster.sendMessage("§5O susto foi enviado para "+target.getName()+".");
    }
    @EventHandler public void inventoryClick(InventoryClickEvent e) {
        if(!(e.getWhoClicked() instanceof Player p)) return;
        String title=ChatColor.stripColor(e.getView().getTitle());
        if(title.equals("CREEPYPASTA // CONTROLE")) {
            e.setCancelled(true); if(e.getClickedInventory()!=e.getView().getTopInventory()) return;
            if(e.getSlot()==11) activate(p); else if(e.getSlot()==13) deactivate(p); else if(e.getSlot()==22) p.closeInventory();
            return;
        }
        if(title.equals("ESCOLHER VÍTIMA")) {
            e.setCancelled(true); if(e.getClickedInventory()!=e.getView().getTopInventory()) return;
            if(e.getSlot()==49){openControl(p);return;}
            UUID id=targets.getOrDefault(p.getUniqueId(),Map.of()).get(e.getSlot());
            Player target=id==null?null:Bukkit.getPlayer(id);
            if(target!=null && isActive(p)) {p.closeInventory();scare(p,target);}
        }
    }
    @EventHandler public void interact(PlayerInteractEvent e) {
        Player p=e.getPlayer(); if(!isActive(p) || e.getItem()==null || !e.getItem().hasItemMeta()) return;
        String action=e.getItem().getItemMeta().getPersistentDataContainer().get(powerKey,PersistentDataType.STRING);
        if(action==null) return;
        e.setCancelled(true);
        switch(action) {
            case "vanish" -> vanish(p);
            case "reappear" -> reappear(p);
            case "scare" -> openTargets(p);
            case "whisper" -> { for(Player t:Bukkit.getOnlinePlayers()) if(!t.equals(p)) t.sendMessage("§8§o[... uma voz ecoa à distância ...]"); p.getWorld().playSound(p.getLocation(),Sound.ENTITY_WARDEN_LISTENING,1f,.7f); }
            case "trail" -> { p.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,p.getLocation(),70,.7,.5,.7,.02); p.getWorld().playSound(p.getLocation(),Sound.BLOCK_SCULK_SHRIEKER_SHRIEK,.8f,.6f); }
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST) public void commandTargetGuard(PlayerCommandPreprocessEvent e) {
        if (!isActive(e.getPlayer())) {
            String raw=e.getMessage().toLowerCase(Locale.ROOT);
            String original=plugin.getConfig().getString("creepypasta.owner", ".Spiderzinpvp").toLowerCase(Locale.ROOT);
            if(raw.contains(original)) { e.setCancelled(true); e.getPlayer().sendMessage("§8A entidade não pode ser localizada."); }
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST) public void damage(EntityDamageEvent e) {
        if(e.getEntity() instanceof Player p && isActive(p)) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST) public void death(PlayerDeathEvent e) {
        if(e.getEntity().getKiller()!=null && isActive(e.getEntity().getKiller()))
            e.deathMessage(Component.text("§8§lA ENTIDADE §7matou §f"+e.getEntity().getName()));
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        if(isActive(e.getPlayer())) {
            Player p=e.getPlayer(); active.remove(p.getUniqueId()); disappeared.remove(p.getUniqueId());
            p.setInvulnerable(false);
            ItemStack[] old=savedHotbars.remove(p.getUniqueId()); if(old!=null) for(int i=0;i<5;i++) p.getInventory().setItem(i,old[i]);
            GameMode gm=previousModes.remove(p.getUniqueId()); if(gm!=null) p.setGameMode(gm);
            for(Player viewer:Bukkit.getOnlinePlayers()) if(!viewer.equals(p)) viewer.showPlayer(plugin,p);
        }
    }
    @EventHandler public void join(PlayerJoinEvent e) {
        if(isActive(e.getPlayer())) { e.joinMessage(null); Bukkit.getScheduler().runTask(plugin,()->{for(Player v:Bukkit.getOnlinePlayers()) if(!v.equals(e.getPlayer())) v.hidePlayer(plugin,e.getPlayer());}); }
    }
    public void shutdown() {
        for(Player p:Bukkit.getOnlinePlayers()) if(isActive(p)) deactivate(p);
    }
}
