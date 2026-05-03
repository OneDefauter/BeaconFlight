package com.extracraftx.minecraft.beaconflight.config;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import com.extracraftx.minecraft.beaconflight.BeaconFlight;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.apache.logging.log4j.Level;

public class Config{
    public static Config INSTANCE = new Config();

    public static Config get() {
        return INSTANCE;
    }

    private static final File configDir = new File("config");
    private static final File configFile = new File("config/" + BeaconFlight.MOD_ID + "_config.json");
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().setLenient().serializeNulls().create();

    public int minBeaconLevel = 4;
    public String mainHandItem;
    public transient Item mainHand;
    public String offHandItem;
    public transient Item offHand;
    public String anyHandItem;
    public transient Item anyHand;
    public String headItem;
    public transient Item head;
    public String chestItem;
    public transient Item chest;
    public String legsItem;
    public transient Item legs;
    public String feetItem;
    public transient Item feet;
    public String[] advancementsRequired = new String[]{"minecraft:end/elytra"};
    public transient Identifier[] advancements;
    public float xpDrainRate = 0;
    public int flightLingerTime;
    public int slowFallingTime = 10;
    public String logLevel = "INFO";
    public transient Level log;

    public static void loadConfig(){
        try{
            configDir.mkdirs();
            if(configFile.createNewFile()){
                FileWriter fw = new FileWriter(configFile);
                fw.append(gson.toJson(INSTANCE));
                fw.close();
                BeaconFlight.log(Level.INFO, "Default config generated.");
            }else{
                FileReader fr = new FileReader(configFile);
                INSTANCE = gson.fromJson(fr, Config.class);
                fr.close();
                INSTANCE.generateTransients();
                BeaconFlight.log(Level.INFO, "Config loaded.");
                return;
            }
        }catch(Exception e){
            BeaconFlight.log(Level.WARN, "Error loading config, using default values.");
        }
        INSTANCE.generateTransients();
        BeaconFlight.log(Level.INFO, "Active config: " + INSTANCE.describeActiveRequirements());
    }

    public static void saveConfigs(){
        try{
            configDir.mkdirs();
            INSTANCE.generateTransients();
            FileWriter fw = new FileWriter(configFile);
            fw.append(gson.toJson(INSTANCE));
            fw.close();
            BeaconFlight.log(Level.INFO, "Config saved.");
            BeaconFlight.log(Level.INFO, "Active config: " + INSTANCE.describeActiveRequirements());
        }catch(Exception e){
            BeaconFlight.log(Level.ERROR, "Error saving config");
        }
    }

    private void generateTransients(){
        mainHand = null;
        offHand = null;
        anyHand = null;
        head = null;
        chest = null;
        legs = null;
        feet = null;
        advancements = new Identifier[0];
        log = null;
        if(advancementsRequired == null)
            advancementsRequired = new String[0];
        advancements = new Identifier[advancementsRequired.length];
        for(int i = 0; i < advancements.length; i++){
            advancements[i] = Identifier.parse(advancementsRequired[i]);
        }
        if(mainHandItem != null)
            mainHand = getItem(mainHandItem);
        if(offHandItem != null)
            offHand = getItem(offHandItem);
        if(anyHandItem != null)
            anyHand = getItem(anyHandItem);
        if(headItem != null)
            head = getItem(headItem);
        if(chestItem != null)
            chest = getItem(chestItem);
        if(legsItem != null)
            legs = getItem(legsItem);
        if(feetItem != null)
            feet = getItem(feetItem);
        if(logLevel == null)
            logLevel = "INFO";
        log = Level.getLevel(logLevel);
    }

    public String describeActiveRequirements() {
        return "minBeaconLevel=" + minBeaconLevel
                + ", mainHand=" + describeItem(mainHandItem)
                + ", offHand=" + describeItem(offHandItem)
                + ", anyHand=" + describeItem(anyHandItem)
                + ", head=" + describeItem(headItem)
                + ", chest=" + describeItem(chestItem)
                + ", legs=" + describeItem(legsItem)
                + ", feet=" + describeItem(feetItem)
                + ", advancements=" + describeAdvancements()
                + ", xpDrainRate=" + xpDrainRate
                + ", flightLingerTime=" + flightLingerTime
                + ", slowFallingTime=" + slowFallingTime
                + ", logLevel=" + logLevel;
    }

    private static String describeItem(String itemId) {
        return itemId == null || itemId.isBlank() ? "<none>" : itemId;
    }

    private String describeAdvancements() {
        if (advancementsRequired == null || advancementsRequired.length == 0) {
            return "<none>";
        }
        return String.join(", ", advancementsRequired);
    }

    private static Item getItem(String id){
        Identifier identifier = Identifier.tryParse(id);
        return identifier == null ? null : findItem(identifier);
    }

    public static Item findItem(Identifier identifier) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (identifier.equals(BuiltInRegistries.ITEM.getKey(item))) {
                return item;
            }
        }
        return null;
    }
}
