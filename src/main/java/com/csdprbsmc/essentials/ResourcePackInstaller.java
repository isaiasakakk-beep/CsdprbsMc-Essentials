package com.csdprbsmc.essentials;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates the Java and Bedrock resource packs and installs the Bedrock
 * pack/mapping into common Geyser plugin config locations.
 */
public final class ResourcePackInstaller {
    private ResourcePackInstaller() {}

    public static void install(JavaPlugin plugin) {
        try {
            Path dataFolder = plugin.getDataFolder().toPath();
            Path root = dataFolder.resolve("resourcepacks");
            Files.createDirectories(root);

            byte[] gem = createGemTexture();
            byte[] prestige = createPrestigeTexture();

            Map<String, byte[]> javaFiles = new LinkedHashMap<>();
            javaFiles.put("pack.mcmeta", bytes(
                    "{\"pack\":{\"description\":\"CSDPRBS MC - Recursos visuais\",\"min_format\":[97,1],\"max_format\":97}}"));
            javaFiles.put("assets/csdprbsmc/items/gem.json", bytes(
                    "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"csdprbsmc:item/gem\"}}"));
            javaFiles.put("assets/csdprbsmc/models/item/gem.json", bytes(
                    "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"csdprbsmc:item/gem\"}}"));
            javaFiles.put("assets/csdprbsmc/textures/item/gem.png", gem);
            javaFiles.put("assets/csdprbsmc/font/default.json", bytes(
                    "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"csdprbsmc:font/prestige.png\",\"ascent\":10,\"height\":12,\"chars\":[\"\\uE001\\uE002\\uE003\"]}]}"));
            javaFiles.put("assets/csdprbsmc/textures/font/prestige.png", prestige);

            Path javaZip = root.resolve("CSDPRBS-Java-ResourcePack.zip");
            zip(javaZip, javaFiles);
            String sha1 = sha1(javaZip);
            Files.writeString(root.resolve("CSDPRBS-Java-ResourcePack.sha1"), sha1 + System.lineSeparator(), StandardCharsets.UTF_8);

            Map<String, byte[]> bedrockFiles = new LinkedHashMap<>();
            bedrockFiles.put("manifest.json", bytes(
                    "{\"format_version\":2,\"header\":{\"name\":\"CSDPRBS MC Resources\",\"description\":\"Texturas CSDPRBS MC\",\"uuid\":\"c2f53d5e-2f8e-4e93-9f5d-5c7f7a8c9b11\",\"version\":[1,0,0],\"min_engine_version\":[1,20,0]},\"modules\":[{\"type\":\"resources\",\"uuid\":\"2e3b3a19-1e56-4d6e-90d2-4f9b7c0e5a21\",\"version\":[1,0,0]}]}"));
            bedrockFiles.put("textures/item_texture.json", bytes(
                    "{\"resource_pack_name\":\"CSDPRBS MC Resources\",\"texture_name\":\"atlas.items\",\"texture_data\":{\"csdprbsmc_gem\":{\"textures\":[\"textures/items/gem\"]}}}"));
            bedrockFiles.put("textures/items/gem.png", gem);
            bedrockFiles.put("pack_icon.png", gem);

            Path bedrockPack = root.resolve("CSDPRBS-Bedrock.mcpack");
            zip(bedrockPack, bedrockFiles);

            String mapping = """
                    {
                      "format_version": 2,
                      "items": {
                        "minecraft:diamond": [
                          {
                            "type": "definition",
                            "model": "csdprbsmc:gem",
                            "bedrock_identifier": "csdprbsmc:gem",
                            "display_name": "Gema CSDPRBS",
                            "bedrock_options": {
                              "icon": "csdprbsmc_gem",
                              "creative_category": "none"
                            }
                          }
                        ]
                      }
                    }
                    """;
            Path mappingFile = root.resolve("CSDPRBS-Geyser-Mapping-v2.json");
            Files.writeString(mappingFile, mapping, StandardCharsets.UTF_8);

            int installed = installIntoGeyser(plugin, dataFolder, bedrockPack, mappingFile);

            String readme = """
                    CSDPRBS MC - PACOTES DE RECURSOS

                    JAVA (instalação no servidor):
                    Arquivo: CSDPRBS-Java-ResourcePack.zip
                    SHA1: %s
                    Hospede o ZIP em uma URL HTTPS pública. Depois, no server.properties, configure:
                    resource-pack=COLE_AQUI_A_URL_HTTPS_DO_ZIP
                    resource-pack-sha1=%s
                    Reinicie o servidor. O plugin gera o ZIP e o SHA1, mas não consegue criar sozinho uma URL HTTPS pública.

                    BEDROCK (Geyser):
                    O plugin instalou os arquivos em %d diretório(s) Geyser detectado(s).
                    O .mcpack e o mapeamento v2 também ficam nesta pasta para instalação manual.
                    Confirme em Geyser config.yml: gameplay.enable-custom-content: true
                    Reinicie o Geyser/servidor após alterar a configuração.

                    IMPORTANTE:
                    O item usa o modelo Java csdprbsmc:gem e o identificador Bedrock csdprbsmc:gem.
                    O pacote Bedrock e o mapeamento precisam estar juntos no Geyser.
                    Os símbolos de fonte Java são exclusivos do Java; eles não são enviados como ícones de nametag no Bedrock.
                    """.formatted(sha1, sha1, installed);
            Files.writeString(root.resolve("LEIA-ME.txt"), readme, StandardCharsets.UTF_8);

            plugin.getLogger().info("Pacotes Java e Bedrock gerados em " + root);
            plugin.getLogger().info("SHA1 do pacote Java: " + sha1);
            if (installed == 0) {
                plugin.getLogger().warning("Nenhuma pasta Geyser foi detectada. Use os arquivos de resourcepacks manualmente nas pastas packs e custom_mappings do Geyser.");
            } else {
                plugin.getLogger().info("Pacote Bedrock e mapeamento instalados em " + installed + " diretório(s) Geyser.");
            }
        } catch (Exception ex) {
            plugin.getLogger().severe("Não foi possível preparar os pacotes de recursos: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static int installIntoGeyser(JavaPlugin plugin, Path dataFolder, Path bedrockPack, Path mappingFile) throws IOException {
        Path pluginsDirectory = dataFolder.getParent();
        Path serverRoot = pluginsDirectory == null ? null : pluginsDirectory.getParent();
        int installed = 0;
        if (pluginsDirectory != null) installed += installGeyserChildren(pluginsDirectory, bedrockPack, mappingFile, plugin);
        if (serverRoot != null) {
            Path configDirectory = serverRoot.resolve("config");
            if (Files.isDirectory(configDirectory)) installed += installGeyserChildren(configDirectory, bedrockPack, mappingFile, plugin);
            // Geyser Standalone keeps packs and mappings beside its jar.
            if (Files.isRegularFile(serverRoot.resolve("Geyser-Standalone.jar")) ||
                    (Files.isRegularFile(serverRoot.resolve("config.yml")) && Files.isDirectory(serverRoot.resolve("extensions")))) {
                installGeyserFiles(serverRoot, bedrockPack, mappingFile, plugin);
                installed++;
            }
        }
        return installed;
    }

    private static int installGeyserChildren(Path parent, Path bedrockPack, Path mappingFile, JavaPlugin plugin) throws IOException {
        if (!Files.isDirectory(parent)) return 0;
        int installed = 0;
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(parent)) {
            for (Path directory : entries) {
                if (!Files.isDirectory(directory)) continue;
                String folder = directory.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                if (!(folder.equals("geyser") || folder.startsWith("geyser-"))) continue;
                installGeyserFiles(directory, bedrockPack, mappingFile, plugin);
                installed++;
            }
        }
        return installed;
    }

    private static void installGeyserFiles(Path geyserDirectory, Path bedrockPack, Path mappingFile, JavaPlugin plugin) throws IOException {
        Path packs = geyserDirectory.resolve("packs");
        Path mappings = geyserDirectory.resolve("custom_mappings");
        Files.createDirectories(packs);
        Files.createDirectories(mappings);
        Files.copy(bedrockPack, packs.resolve("CSDPRBS-Bedrock.mcpack"), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(mappingFile, mappings.resolve("csdprbsmc-items-v2.json"), StandardCopyOption.REPLACE_EXISTING);
        Path config = geyserDirectory.resolve("config.yml");
        if (Files.isRegularFile(config)) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(config.toFile());
            if (!yaml.getBoolean("gameplay.enable-custom-content", false)) {
                yaml.set("gameplay.enable-custom-content", true);
                yaml.save(config.toFile());
                plugin.getLogger().info("Geyser: enable-custom-content ativado em " + config);
            }
        }
        plugin.getLogger().info("Pacote Bedrock e mapeamento instalados em " + geyserDirectory);
    }
    private static String sha1(Path file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static void zip(Path target, Map<String, byte[]> files) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(target))) {
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
                out.putNextEntry(new ZipEntry(entry.getKey()));
                out.write(entry.getValue());
                out.closeEntry();
            }
        }
    }

    private static byte[] createGemTexture() throws IOException {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        Polygon gem = new Polygon(new int[]{16,29,25,16,7,3}, new int[]{2,8,24,30,24,8}, 6);
        g.setColor(new Color(10, 72, 125)); g.fillPolygon(gem);
        g.setColor(new Color(28, 180, 245)); g.fillPolygon(new int[]{16,29,16}, new int[]{2,8,30}, 3);
        g.setColor(new Color(95, 225, 255)); g.fillPolygon(new int[]{16,3,16}, new int[]{2,8,30}, 3);
        g.setColor(new Color(210, 250, 255)); g.fillPolygon(new int[]{16,10,16}, new int[]{4,9,20}, 3);
        g.setColor(new Color(5, 45, 90)); g.drawPolygon(gem);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static byte[] createPrestigeTexture() throws IOException {
        BufferedImage image = new BufferedImage(48, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        Color[] colors = {new Color(255, 190, 40), new Color(210, 220, 230), new Color(190, 105, 65)};
        for (int i = 0; i < 3; i++) {
            int x = i * 16;
            Polygon medal = new Polygon(new int[]{x+8,x+14,x+12,x+8,x+4,x+2}, new int[]{1,6,12,15,12,6}, 6);
            g.setColor(colors[i]); g.fillPolygon(medal);
            g.setColor(colors[i].brighter()); g.drawLine(x+8,3,x+8,12);
            g.setColor(new Color(70, 55, 35)); g.drawPolygon(medal);
        }
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
