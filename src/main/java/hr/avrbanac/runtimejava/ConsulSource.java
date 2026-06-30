package hr.avrbanac.runtimejava;

import com.ecwid.consul.v1.ConsulClient;
import com.ecwid.consul.v1.Response;
import com.ecwid.consul.v1.kv.model.GetValue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads values from Consul's KV store. Wraps an {@link ConsulClient}; can be used standalone (e.g. very
 * early during context initialization, before beans exist) by constructing it with {@code new ConsulClient(host, port)}.
 */
public class ConsulSource {

    private final ConsulClient consulClient;

    public ConsulSource(ConsulClient consulClient) {
        this.consulClient = consulClient;
    }

    /**
     * @param key Consul KV path
     * @return the decoded value, or {@code null} if the key does not exist
     */
    public String read(String key) {
        Response<GetValue> response = consulClient.getKVValue(key);
        GetValue value = response.getValue();
        return value == null ? null : value.getDecodedValue();
    }

    /**
     * Recursively reads every value under a KV prefix (the prefix behaves like a "folder").
     *
     * @param prefix Consul KV path prefix, e.g. {@code runtime-java/plugins/}
     * @return ordered map of {@code key -> decoded value}; folder markers and empty values are skipped
     */
    public Map<String, String> readFolder(String prefix) {
        Response<List<GetValue>> response = consulClient.getKVValues(prefix);
        List<GetValue> values = response.getValue();
        Map<String, String> result = new LinkedHashMap<>();
        if (values != null) {
            for (GetValue value : values) {
                String key = value.getKey();
                if (key == null || key.endsWith("/")) {
                    continue; // skip folder markers
                }
                String decoded = value.getDecodedValue();
                if (decoded != null && !decoded.isBlank()) {
                    result.put(key, decoded);
                }
            }
        }
        return result;
    }
}
