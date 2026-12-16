package dev.meak.http;

import dev.meak.UploadConfiguration;
import dev.meak.context.ApplicationProperties;
import dev.meak.context.DefaultComponent;

@DefaultComponent
public class DefaultUploadConfiguration implements UploadConfiguration {

    @Override
    public long getMaxFileSize() {
        return UploadConfiguration.parseSize(
                ApplicationProperties.getProperty("meak.upload.max-file-size"),
                UploadConfiguration.DEFAULT_MAX_FILE_SIZE
        );
    }

    @Override
    public long getMaxRequestSize() {
        return UploadConfiguration.parseSize(
                ApplicationProperties.getProperty("meak.upload.max-request-size"),
                UploadConfiguration.DEFAULT_MAX_REQUEST_SIZE
        );
    }
}
