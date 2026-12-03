package io.github.eduardosantiag0.kaizan_companion.features.analysis;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.JobStatus;
import io.github.eduardosantiag0.kaizan_companion.features.analysis.dtos.runpod.RunPodCancelRequest;
import io.github.eduardosantiag0.kaizan_companion.features.analysis.dtos.runpod.RunPodCancelledResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;


@Service
@Slf4j
public class RunPodCancelClient {

    private static final String SECRET_HEADER = "X-Kaizen-Secret";
    private static final String ENDPOINT = "/cancel";

    private final RestTemplate rest = new RestTemplate();

    @Value("${katago.runpod.status.url}")
    private String runpodStatusUrl;

    @Value("${katago.runpod.header-secret}")
    private String runpodHeaderSecret;

    public JobStatus cancel(String correlationId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(SECRET_HEADER, runpodHeaderSecret);

        try {
            RunPodCancelledResponse response = rest.postForObject(
                    runpodStatusUrl + ENDPOINT,
                    new HttpEntity<>(new RunPodCancelRequest(correlationId), headers),
                    RunPodCancelledResponse.class
            );

            return response == null ? null : mapStatus(response.status());
        } catch (HttpClientErrorException.NotFound e) {
            log.info("Job {} não encontrado no RunPod/status-api ao cancelar — já concluído ou inexistente", correlationId);
            return JobStatus.CANCELLED;
        } catch (RestClientException e) {
            log.warn("Falha ao cancelar job {} no RunPod/status-api: {}", correlationId, e.getMessage());
            return null;
        }
    }


    private JobStatus mapStatus(String rawStatus) {
        if (rawStatus == null) {
            return null;
        }

        return switch (rawStatus.toUpperCase()) {
            case "COMPLETED" -> JobStatus.COMPLETED;
            case "FAILED" -> JobStatus.FAILED;
            default -> JobStatus.CANCELLED;
        };
    }
}
