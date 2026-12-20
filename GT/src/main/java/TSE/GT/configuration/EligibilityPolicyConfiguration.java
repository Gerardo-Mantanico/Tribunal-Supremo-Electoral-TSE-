package TSE.GT.configuration;

import TSE.GT.electorado.domain.CitizenEligibilityPolicy;
import TSE.GT.electorado.domain.EligibilityPolicy;
import TSE.GT.gestion.domain.CandidateEligibilityPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class EligibilityPolicyConfiguration {
    @Bean
    public EligibilityPolicy eligibilityPolicy() {
        return new CitizenEligibilityPolicy();
    }

    @Bean
    public CandidateEligibilityPolicy candidateEligibilityPolicy() {
        return new CandidateEligibilityPolicy();
    }
}
