package javax.microedition.media;

import java.io.InputStream;

public abstract class DataSource {
        public abstract InputStream getStream();

        public abstract String getContentType();

        public abstract String getLocator();
}
