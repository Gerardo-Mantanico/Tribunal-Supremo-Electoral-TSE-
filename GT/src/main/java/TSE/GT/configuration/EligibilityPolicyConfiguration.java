package TSE.GT.configuration;

import TSE.GT.electorado.domain.CitizenEligibilityPolicy;
import TSE.GT.electorado.domain.EligibilityPolicy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidateEligibilityPolicy;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.MunicipalityCoveragePolicy;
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

    @Bean
    public MunicipalityCoveragePolicy municipalityCoveragePolicy(CenterRepository centers, CandidacyRepository candidacies) {
        return new MunicipalityCoveragePolicy(centers, candidacies);
    }
}
