package com.udaan.udaan_backend;

import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.TalentDiscoveryResponse;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.service.TalentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalentServiceDiscoveryTest {

    @Mock
    private TalentRepository talentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TalentService talentService;

    @Test
    void getAllTalentsForDiscoveryMapsCreatorNamesAndUsesFallback() {
        Talent t1 = new Talent();
        t1.setTalentName("Painting");
        t1.setCategory("Art");
        t1.setDescription("Oil and acrylic landscapes.");
        t1.setAchievement("First solo exhibition");
        t1.setEmail("aarav@example.com");

        Talent t2 = new Talent();
        t2.setTalentName("Tabla");
        t2.setCategory("Music");
        t2.setDescription("Classical percussion.");
        t2.setAchievement("State level finalist");
        t2.setEmail("unknown@example.com");

        User u1 = new User();
        u1.setFullName("Aarav Sharma");
        u1.setEmail("aarav@example.com");
        u1.setPassword("secret-hash");

        when(talentRepository.findAllEffectivePublic()).thenReturn(List.of(t1, t2));
        when(userRepository.findByEmailIn(anyCollection())).thenReturn(List.of(u1));

        List<TalentDiscoveryResponse> results = talentService.getAllTalentsForDiscovery();

        assertEquals(2, results.size());
        assertEquals("Painting", results.get(0).talentName());
        assertEquals("Aarav Sharma", results.get(0).creatorName());
        assertEquals("Tabla", results.get(1).talentName());
        assertEquals("UDAAN Member", results.get(1).creatorName());
    }
}
