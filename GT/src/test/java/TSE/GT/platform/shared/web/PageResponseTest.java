package TSE.GT.platform.shared.web;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageResponseTest {
    @Test
    void slicesTheRequestedPageAndReportsTotals() {
        PageResponse<Integer> page = PageResponse.of(List.of(1, 2, 3, 4, 5), 1, 2);

        assertThat(page.content()).containsExactly(3, 4);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(PageResponse.of(List.of(1, 2), 5, 2).content()).isEmpty();
    }

    @Test
    void rejectsInvalidPageParameters() {
        assertThatThrownBy(() -> PageResponse.of(List.of(), -1, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PageResponse.of(List.of(), 0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PageResponse.of(List.of(), 0, 500)).isInstanceOf(IllegalArgumentException.class);
    }
}
