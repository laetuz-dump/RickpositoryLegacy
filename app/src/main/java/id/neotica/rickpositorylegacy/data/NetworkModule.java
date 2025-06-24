package id.neotica.rickpositorylegacy.data;

import static android.content.ContentValues.TAG;

import android.os.Build;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

import javax.inject.Singleton;
import dagger.Module;
import dagger.Provides;
import id.neotica.rickpositorylegacy.utils.Constants;
import okhttp3.ConnectionSpec;
import okhttp3.OkHttpClient;
import okhttp3.TlsVersion;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public class NetworkModule {
    @Provides
    @Singleton
    Gson provideGson() {
        return new GsonBuilder().create();
    }

    @Provides
    @Singleton
    OkHttpClient provideOkHttpClient() {
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .connectTimeout(30, TimeUnit.SECONDS) // Optional: Add timeouts
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS);

        // Attempt to configure for older Android versions (API 16-20)
        // This is a best-effort attempt and might still fail if the server
        // strictly requires TLS 1.2+ and the device cannot provide it
        // without Google Play Services ProviderInstaller.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.KITKAT_WATCH) { // API 20 and below
            Log.d(TAG, "Applying legacy TLS settings for API " + Build.VERSION.SDK_INT);
            try {
                // This is a common ConnectionSpec for older devices trying to enable TLS 1.2
                // However, the device log says it only supports TLSv1 (1.0).
                // Let's try a spec that includes TLS 1.0 but also tries for 1.2.
                // OkHttp 3.12+ attempts to enable TLS 1.2 on these platforms if possible.
                ConnectionSpec cs = new ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                        .tlsVersions(TlsVersion.TLS_1_2, TlsVersion.TLS_1_1, TlsVersion.TLS_1_0) // Order matters, try modern first
                        .build();

                // Alternative: A spec strictly for what the device reported (TLS 1.0)
                // This is VERY LIKELY to be rejected by modern servers.
                /*
                List<CipherSuite> cipherSuites = new ArrayList<>();
                cipherSuites.add(CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256); // Common TLS 1.2 cipher
                cipherSuites.add(CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA);   // Common TLS 1.0/1.1 cipher
                cipherSuites.add(CipherSuite.TLS_RSA_WITH_AES_128_CBC_SHA);         // Common TLS 1.0/1.1 cipher
                // Add more compatible ciphers if needed, but this gets complex.

                ConnectionSpec tls10Spec = new ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS) // Start with a base
                    .tlsVersions(TlsVersion.TLS_1_0)
                    .cipherSuites(cipherSuites.toArray(new CipherSuite[0]))
                    .build();
                clientBuilder.connectionSpecs(Collections.singletonList(tls10Spec));
                */

                clientBuilder.connectionSpecs(Collections.singletonList(cs));


                // The following is a more involved way to force TLS 1.2, often used as a last resort.
                // It might not be necessary if the ConnectionSpec above works with OkHttp's internal handling.
                // SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
                // sslContext.init(null, null, null);
                // SSLSocketFactory socketFactory = new Tls12SocketFactory(sslContext.getSocketFactory());
                // clientBuilder.sslSocketFactory(socketFactory, defaultTrustManager());


                Log.d(TAG, "Applied custom ConnectionSpec for older Android.");

            } catch (Exception e) {
                Log.e(TAG, "Error while setting TLS 1.2 for older Android, falling back to default.", e);
                // Fallback to OkHttp's default behavior if custom setup fails
            }
        } else {
            // For API 21+ (Lollipop and above), OkHttp's defaults are generally fine
            // and TLS 1.2+ is well supported.
            Log.d(TAG, "Using default OkHttp settings for API " + Build.VERSION.SDK_INT);
        }

        return clientBuilder.build();
    }

    @Provides
    @Singleton
    Retrofit provideRetrofit(OkHttpClient okHttpClient, Gson gson) {
        return new Retrofit.Builder()
                .baseUrl(Constants.BASE_URL)
//                .baseUrl("https://api.neotica.id/")
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.create())
                .build();
    }

    @Provides
    @Singleton
    ApiService provideApiService(Retrofit retrofit) {
        return retrofit.create(ApiService.class);
    }
}
