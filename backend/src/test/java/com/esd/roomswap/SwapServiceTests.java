package com.esd.roomswap;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapStatus;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import com.esd.roomswap.service.SwapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:swaptest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SwapServiceTests {

    @Autowired SwapService swapService;
    @Autowired StudentRepository students;
    @Autowired SwapApplicationRepository swaps;

    Student s(String email) { return students.findByEmail(email).orElseThrow(); }
    String room(String email) { return s(email).getRoom().getRoomNumber(); }

    @Test
    void acceptSwapsRoomsAndCancelsOtherPendingRequests() {
        Long khushi = s("khushi@iiitb.ac.in").getId();
        Long priti = s("priti@iiitb.ac.in").getId();
        Long suchi = s("suchi@iiitb.ac.in").getId();
        Long nityashree = s("nityashree@iiitb.ac.in").getId();

        var main = swapService.create(khushi, new CreateSwapRequest(priti, "Closer to my friends"));
        var other1 = swapService.create(suchi, new CreateSwapRequest(khushi, null)); // involves khushi
        var other2 = swapService.create(priti, new CreateSwapRequest(nityashree, null));  // involves priti
        var unrelated = swapService.create(suchi, new CreateSwapRequest(nityashree, null));

        assertThat(swapService.incoming(priti, true)).extracting("id").containsExactly(main.id());

        swapService.accept(priti, main.id(), null);

        assertThat(room("khushi@iiitb.ac.in")).isEqualTo("102");
        assertThat(room("priti@iiitb.ac.in")).isEqualTo("101");
        assertThat(swaps.findById(main.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.ACCEPTED);
        assertThat(swaps.findById(other1.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.CANCELLED);
        assertThat(swaps.findById(other2.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.CANCELLED);
        assertThat(swaps.findById(unrelated.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.PENDING);
    }

    @Test
    void rejectLeavesRoomsUnchanged() {
        Long khushi = s("khushi@iiitb.ac.in").getId();
        Long priti = s("priti@iiitb.ac.in").getId();
        var r = swapService.create(khushi, new CreateSwapRequest(priti, null));

        swapService.reject(priti, r.id(), null);

        assertThat(room("khushi@iiitb.ac.in")).isEqualTo("101");
        assertThat(room("priti@iiitb.ac.in")).isEqualTo("102");
        assertThat(swaps.findById(r.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.REJECTED);
    }

    @Test
    void onlyRecipientCanRespondAndNoDuplicates() {
        Long khushi = s("khushi@iiitb.ac.in").getId();
        Long priti = s("priti@iiitb.ac.in").getId();
        var r = swapService.create(khushi, new CreateSwapRequest(priti, null));

        assertThatThrownBy(() -> swapService.accept(khushi, r.id(), null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> swapService.create(khushi, new CreateSwapRequest(priti, null)))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> swapService.create(khushi, new CreateSwapRequest(khushi, null)))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void historyShowsDecidedRequestsFromBothSides() {
        Long khushi = s("khushi@iiitb.ac.in").getId();
        Long priti = s("priti@iiitb.ac.in").getId();
        Long suchi = s("suchi@iiitb.ac.in").getId();

        var sent = swapService.create(khushi, new CreateSwapRequest(priti, null));
        var got = swapService.create(suchi, new CreateSwapRequest(khushi, null));
        var stillPending = swapService.create(khushi, new CreateSwapRequest(s("nityashree@iiitb.ac.in").getId(), null));
        swapService.reject(priti, sent.id(), null);
        swapService.cancel(suchi, got.id());

        assertThat(swapService.history(khushi)).extracting("id")
                .containsExactlyInAnyOrder(sent.id(), got.id())
                .doesNotContain(stillPending.id());
    }
}
