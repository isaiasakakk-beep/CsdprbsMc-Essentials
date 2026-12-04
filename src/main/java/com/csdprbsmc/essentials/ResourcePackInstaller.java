package com.csdprbsmc.essentials;

import org.bukkit.plugin.java.JavaPlugin;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Creates the companion Java and Bedrock resource-pack files from assets
 * shipped with the plugin. Java still needs an HTTPS pack URL configured
 * in server.properties; Bedrock packs are copied to Geyser's packs folder.
 */
public final class ResourcePackInstaller {
    private ResourcePackInstaller() {}

    public static void install(JavaPlugin plugin) {
        try {
            Path root = plugin.getDataFolder().toPath().resolve("resourcepacks");
            Files.createDirectories(root);
            byte[] gem = createGemTexture();
            byte[] prestige = createPrestigeTexture();

            Map<String, byte[]> javaFiles = new LinkedHashMap<>();
            javaFiles.put("pack.mcmeta", bytes("{\"pack\":{\"description\":\"CSDPRBS MC - Recursos visuais\",\"min_format\":[97,1],\"max_format\":97}}"));
            javaFiles.put("assets/csdprbsmc/items/gem.json", bytes("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"csdprbsmc:item/gem\"}}"));
            javaFiles.put("assets/csdprbsmc/models/item/gem.json", bytes("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"csdprbsmc:item/gem\"}}"));
            javaFiles.put("assets/csdprbsmc/textures/item/gem.png", gem);
            javaFiles.put("assets/csdprbsmc/font/default.json", bytes("{\"providers\":[{\"type\":\"bitmap\",\"file\":\"csdprbsmc:font/prestige.png\",\"ascent\":10,\"height\":12,\"chars\":[\"\\uE001\\uE002\\uE003\"]}]}"));
            javaFiles.put("assets/csdprbsmc/textures/font/prestige.png", prestige);
            Path javaZip = root.resolve("CSDPRBS-Java-ResourcePack.zip");
            zip(javaZip, javaFiles);

            Map<String, byte[]> bedrockFiles = new LinkedHashMap<>();
            bedrockFiles.put("manifest.json", bytes("{\"format_version\":2,\"header\":{\"name\":\"CSDPRBS MC Resources\",\"description\":\"Texturas CSDPRBS MC\",\"uuid\":\"c2f53d5e-2f8e-4e93-9f5d-5c7f7a8c9b11\",\"version\":[1,0,0],\"min_engine_version\":[1,20,0]},\"modules\":[{\"type\":\"resources\",\"uuid\":\"2e3b3a19-1e56-4d6e-90d2-4f9b7c0e5a21\",\"version\":[1,0,0]}]}"));
            bedrockFiles.put("textures/item_texture.json", bytes("{\"resource_pack_name\":\"CSDPRBS MC Resources\",\"texture_name\":\"atlas.items\",\"texture_data\":{\"csdprbsmc_gem\":{\"textures\":[\"textures/items/gem\"]}}}"));
            bedrockFiles.put("textures/items/gem.png", gem);
            bedrockFiles.put("pack_icon.png", gem);
            Path bedrockPack = root.resolve("CSDPRBS-Bedrock.mcpack");
            zip(bedrockPack, bedrockFiles);

            // Geyser custom-items v2: the mapping and Bedrock pack must both be installed.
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

            Path pluginsDirectory = plugin.getDataFolder().toPath().getParent();
            boolean installedIntoGeyser = false;
            if (Files.isDirectory(pluginsDirectory)) {
                try (DirectoryStream<Path> directories = Files.newDirectoryStream(pluginsDirectory)) {
                    for (Path directory : directories) {
                        String folder = directory.getFileName().toString();
                        if (!Files.isDirectory(directory) ||
                                !(folder.equalsIgnoreCase("Geyser") || folder.startsWith("Geyser-"))) continue;
                        Path geyserPacks = directory.resolve("packs");
                        Path customMappings = directory.resolve("custom_mappings");
                        Files.createDirectories(geyserPacks);
                        Files.createDirectories(customMappings);
                        Files.copy(bedrockPack, geyserPacks.resolve(bedrockPack.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                        Files.copy(mappingFile, customMappings.resolve("csdprbsmc-items-v2.json"), StandardCopyOption.REPLACE_EXISTING);
                        plugin.getLogger().info("Pacote Bedrock e mapeamento v2 instalados em " + folder + ".");
                        installedIntoGeyser = true;
                    }
                }
            }
            if (!installedIntoGeyser) {
                plugin.getLogger().warning("Pasta do Geyser não encontrada. Copie CSDPRBS-Bedrock.mcpack para Geyser/packs e CSDPRBS-Geyser-Mapping-v2.json para Geyser/custom_mappings.");
            }

            Files.writeString(root.resolve("LEIA-ME.txt"),
                    "CSDPRBS MC - PACOTES DE RECURSOS\n\n" +
                    "Java: hospede CSDPRBS-Java-ResourcePack.zip em uma URL HTTPS pública e configure server.properties: " +
                    "resource-pack=<URL_HTTPS> e resource-pack-sha1=<SHA1_DO_ZIP>. Reinicie o servidor.\n\n" +
                    "Bedrock: CSDPRBS-Bedrock.mcpack é gerado nesta pasta. O plugin copia o pacote para Geyser/packs e o mapeamento v2 para Geyser/custom_mappings. " +
                    "Em Geyser/config.yml, mantenha gameplay.enable-custom-content: true. Reinicie o Geyser/servidor.\n\n" +
                    "Observação: a textura Bedrock é fornecida como pacote-base; a associação de itens personalizados " +
                    "depende da versão/configuração de custom items do Geyser.\n",
                    StandardCharsets.UTF_8);
            plugin.getLogger().info("Pacotes de recursos Java e Bedrock gerados em " + root);
        } catch (Exception ex) {
            plugin.getLogger().severe("Não foi possível preparar os pacotes de recursos: " + ex.getMessage());
        }
    }

    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }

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
