package com.example.persistence;

import com.example.persistence.entity.Member;
import com.example.persistence.entity.Team;
import com.example.persistence.repository.MemberRepository;
import com.example.persistence.repository.TeamRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class LazyLoadingTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @BeforeEach
    void setUp() {
        Team team = new Team("팀A");
        teamRepository.save(team);

        Member member1 = new Member("회원1");
        Member member2 = new Member("회원2");
        member1.changeTeam(team);
        member2.changeTeam(team);

        memberRepository.save(member1);
        memberRepository.save(member2);

        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("지연 로딩 테스트 - 프록시 객체")
    void lazyLoadingTest() {
        // when
        System.out.println("========== Member 조회 ==========");
        Member member = memberRepository.findById(1L).orElseThrow();

        System.out.println("========== Team은 프록시 객체 ==========");
        Team team = member.getTeam();

        System.out.println("========== Team 실제 사용 시점 (초기화) ==========");
        String teamName = team.getName();
        System.out.println("Team 이름: " + teamName);

        // then
        assertThat(teamName).isEqualTo("팀A");
    }

    @Test
    @DisplayName("지연 로딩 - Member만 사용하는 경우")
    void lazyLoadingOnlyMemberTest() {
        // when
        System.out.println("========== Member 조회 ==========");
        Member member = memberRepository.findById(1L).orElseThrow();

        System.out.println("========== Member만 사용 (Team 조회 쿼리 실행 안됨) ==========");
        System.out.println("Member 이름: " + member.getName());

        // then
        assertThat(member.getName()).isEqualTo("회원1");
    }

    @Test
    @DisplayName("즉시 로딩의 문제 - N+1 발생 가능성")
    void eagerLoadingProblemTest() {
        // when
        System.out.println("========== 모든 Member 조회 (JPQL) ==========");
        // JPQL은 즉시 로딩을 무시하고 일단 Member만 조회
        // 이후 각 Member의 Team을 가져오기 위해 추가 쿼리 발생 가능
        var members = memberRepository.findAll();

        System.out.println("========== 조회된 Member 수: " + members.size() + " ==========");

        // then
        assertThat(members).hasSize(2);
    }
}
