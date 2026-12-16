package dev.meak.auth.idp;

import lombok.NonNull;
import dev.meak.context.Component;
import dev.meak.utils.http.HttpUtils;

import java.net.HttpURLConnection;

@Component
class ExternalIDPConnectionFactory {

    HttpURLConnection createPostConnectionFormUrlEncoded(@NonNull String url, @NonNull String requestBody) {
        return HttpUtils.createPostConnectionFormUrlEncoded(url, requestBody);
    }
}
