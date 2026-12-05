package com.esd.roomswap;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapStatus;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapRequestRepository;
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
    @Autowired SwapRequestRepository swaps;

    Student s(String email) { return students.findByEmail(email).orElseThrow(); }
    String room(String email) { return s(email).getRoom().getRoomNumber(); }

    @Test
    void acceptSwapsRoomsAndCancelsOtherPendingRequests() {
        Long aarav = s("aarav@iiitb.ac.in").getId();
        Long diya = s("diya@iiitb.ac.in").getId();
        Long rohan = s("rohan@iiitb.ac.in").getId();
        Long sneha = s("sneha@iiitb.ac.in").getId();

        var main = swapService.create(aarav, new CreateSwapRequest(diya, "Closer to my friends"));
        var other1 = swapService.create(rohan, new CreateSwapRequest(aarav, null)); // involves aarav
        var other2 = swapService.create(diya, new CreateSwapRequest(sneha, null));  // involves diya
        var unrelated = swapService.create(rohan, new CreateSwapRequest(sneha, null));

        assertThat(swapService.incoming(diya, true)).extracting("id").containsExactly(main.id());

        swapService.accept(diya, main.id());

        assertThat(room("aarav@iiitb.ac.in")).isEqualTo("102");
        assertThat(room("diya@iiitb.ac.in")).isEqualTo("101");
        assertThat(swaps.findById(main.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.ACCEPTED);
        assertThat(swaps.findById(other1.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.CANCELLED);
        assertThat(swaps.findById(other2.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.CANCELLED);
        assertThat(swaps.findById(unrelated.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.PENDING);
    }

    @Test
    void rejectLeavesRoomsUnchanged() {
        Long aarav = s("aarav@iiitb.ac.in").getId();
        Long diya = s("diya@iiitb.ac.in").getId();
        var r = swapService.create(aarav, new CreateSwapRequest(diya, null));

        swapService.reject(diya, r.id());

        assertThat(room("aarav@iiitb.ac.in")).isEqualTo("101");
        assertThat(room("diya@iiitb.ac.in")).isEqualTo("102");
        assertThat(swaps.findById(r.id()).orElseThrow().getStatus()).isEqualTo(SwapStatus.REJECTED);
    }

    @Test
    void onlyRecipientCanRespondAndNoDuplicates() {
        Long aarav = s("aarav@iiitb.ac.in").getId();
        Long diya = s("diya@iiitb.ac.in").getId();
        var r = swapService.create(aarav, new CreateSwapRequest(diya, null));

        assertThatThrownBy(() -> swapService.accept(aarav, r.id())).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> swapService.create(aarav, new CreateSwapRequest(diya, null)))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> swapService.create(aarav, new CreateSwapRequest(aarav, null)))
                .isInstanceOf(ApiException.class);
    }
}
