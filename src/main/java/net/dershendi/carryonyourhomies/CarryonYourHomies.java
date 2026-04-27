package net.dershendi.carryonyourhomies;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(CarryonYourHomies.MODID)
public class CarryonYourHomies {

    public static final String MODID = "carryonyourhomies";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CarryonYourHomies(IEventBus modEventBus, ModContainer modContainer) {
    }
}
