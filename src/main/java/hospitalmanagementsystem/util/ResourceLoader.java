package hospitalmanagementsystem.util;

import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;

/** Loads application assets from the classpath so the app also works from a JAR. */
public final class ResourceLoader {

    private static final Logger LOGGER = Logger.getLogger(ResourceLoader.class.getName());
    private static final String LOGO_PATH = "/hospitalmanagementsystem/GUI/Logo.png";

    private ResourceLoader() {
    }

    public static ImageIcon getLogoIcon() {
        URL resource = ResourceLoader.class.getResource(LOGO_PATH);
        if (resource == null) {
            LOGGER.log(Level.WARNING, "Logo resource was not found: {0}", LOGO_PATH);
            return new ImageIcon();
        }
        return new ImageIcon(resource);
    }
}
