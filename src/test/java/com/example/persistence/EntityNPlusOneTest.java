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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class EntityNPlusOneTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @BeforeEach
    void setUp() {
        // 3개의 팀 생성
        Team teamA = new Team("팀A");
        Team teamB = new Team("팀B");
        Team teamC = new Team("팀C");

        teamRepository.save(teamA);
        teamRepository.save(teamB);
        teamRepository.save(teamC);

        // 각 팀에 2명씩 회원 추가
        Member member1 = new Member("회원1");
        Member member2 = new Member("회원2");
        member1.changeTeam(teamA);
        member2.changeTeam(teamA);

        Member member3 = new Member("회원3");
        Member member4 = new Member("회원4");
        member3.changeTeam(teamB);
        member4.changeTeam(teamB);

        Member member5 = new Member("회원5");
        Member member6 = new Member("회원6");
        member5.changeTeam(teamC);
        member6.changeTeam(teamC);

        memberRepository.save(member1);
        memberRepository.save(member2);
        memberRepository.save(member3);
        memberRepository.save(member4);
        memberRepository.save(member5);
        memberRepository.save(member6);

        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("Entity 연관관계 - N+1 문제 발생 (일대다)")
    void entityRelationNPlusOneProblem() {
        // when
        System.out.println("========== Team 전체 조회 (1번의 쿼리) ==========");
        List<Team> teams = teamRepository.findAll();

        System.out.println("========== 각 Team의 Members 조회 (N번의 쿼리) ==========");
        for (Team team : teams) {
            System.out.println("팀: " + team.getName());
            // Team과 연관된 Members를 조회할 때 추가 쿼리 발생
            List<Member> members = team.getMembers();
            System.out.println("  회원 수: " + members.size());
            for (Member member : members) {
                System.out.println("  - " + member.getName());
            }
        }

        // then
        assertThat(teams).hasSize(3);
    }

    @Test
    @DisplayName("Entity 연관관계 - N+1 해결 (JPQL Fetch Join 사용)")
    void entityRelationSolveNPlusOne() {
        // when
        System.out.println("========== JPQL Fetch Join으로 Team과 Members 한 번에 조회 ==========");
        List<Team> teams = em.createQuery(
                "select distinct t from Team t join fetch t.members",
                Team.class
        ).getResultList();

        System.out.println("========== Members 조회 (추가 쿼리 없음) ==========");
        for (Team team : teams) {
            System.out.println("팀: " + team.getName());
            List<Member> members = team.getMembers();
            System.out.println("  회원 수: " + members.size());
            for (Member member : members) {
                System.out.println("  - " + member.getName());
            }
        }

        // then
        assertThat(teams).hasSize(3);
        assertThat(teams.get(0).getMembers()).hasSize(2);
    }

    @Test
    @DisplayName("Entity 연관관계 - Lazy Loading 초기화 시점 확인")
    void lazyLoadingInitializationPoint() {
        // given
        System.out.println("========== Team 하나 조회 ==========");
        Team team = teamRepository.findById(1L).orElseThrow();
        System.out.println("Team 조회 완료: " + team.getName());

        System.out.println("\n========== Members 컬렉션 접근 (프록시 상태) ==========");
        List<Member> members = team.getMembers();
        System.out.println("Members 컬렉션 획득 (아직 초기화 안됨)");

        System.out.println("\n========== Members 실제 사용 (초기화 시점) ==========");
        int size = members.size();
        System.out.println("Members 초기화됨! 회원 수: " + size);

        // then
        assertThat(members).isNotEmpty();
    }

    @Test
    @DisplayName("Entity 연관관계 - 양방향 N+1 문제")
    void bidirectionalNPlusOneProblem() {
        // when
        System.out.println("========== Member 전체 조회 ==========");
        List<Member> members = memberRepository.findAll();

        System.out.println("\n========== 각 Member의 Team 조회 ==========");
        for (Member member : members) {
            // Member -> Team (다대일) 조회
            System.out.println("회원: " + member.getName() + ", 팀: " + member.getTeam().getName());
        }

        em.clear(); // 영속성 컨텍스트 초기화

        System.out.println("\n========== Team 전체 조회 후 Members 조회 ==========");
        List<Team> teams = teamRepository.findAll();

        for (Team team : teams) {
            // Team -> Members (일대다) 조회
            System.out.println("팀: " + team.getName());
            for (Member member : team.getMembers()) {
                System.out.println("  - " + member.getName());
            }
        }

        // then
        assertThat(members).hasSize(6);
        assertThat(teams).hasSize(3);
    }



    @Test
    @DisplayName("성능 테스트 - N+1 문제 vs Fetch Join (대량 데이터)")
    void performanceTestNPlusOneVsFetchJoin() {
        // given - 대량의 테스트 데이터 생성 (100개 팀, 각 팀당 10명의 회원)
        System.out.println("========== 대량 테스트 데이터 생성 중... ==========");
        for (int i = 1; i <= 100; i++) {
            Team team = new Team("성능테스트팀" + i);
            teamRepository.save(team);

            for (int j = 1; j <= 10; j++) {
                Member member = new Member("회원" + i + "-" + j);
                member.changeTeam(team);
                memberRepository.save(member);
            }
        }
        em.flush();
        em.clear();
        System.out.println("데이터 생성 완료: 100개 팀, 1000명 회원\n");

        // 1. N+1 문제 발생하는 경우
        long startTime1 = System.currentTimeMillis();

        System.out.println("========== [방법 1] N+1 문제 발생 시작 ==========");
        List<Team> teams1 = teamRepository.findAll();
        int totalMembers1 = 0;
        for (Team team : teams1) {
            totalMembers1 += team.getMembers().size();
        }

        long endTime1 = System.currentTimeMillis();
        long duration1 = endTime1 - startTime1;
        System.out.println("N+1 문제 발생: " + totalMembers1 + "명 조회");
        System.out.println("소요 시간: " + duration1 + "ms\n");

        em.clear();

        // 2. Fetch Join으로 해결한 경우
        long startTime2 = System.currentTimeMillis();

        System.out.println("========== [방법 2] Fetch Join 시작 ==========");
        List<Team> teams2 = em.createQuery(
                "select distinct t from Team t join fetch t.members",
                Team.class
        ).getResultList();
        int totalMembers2 = 0;
        for (Team team : teams2) {
            totalMembers2 += team.getMembers().size();
        }

        long endTime2 = System.currentTimeMillis();
        long duration2 = endTime2 - startTime2;
        System.out.println("Fetch Join: " + totalMembers2 + "명 조회");
        System.out.println("소요 시간: " + duration2 + "ms\n");

        // 결과 비교
        System.out.println("========== 성능 비교 결과 ==========");
        System.out.println("N+1 문제: " + duration1 + "ms");
        System.out.println("Fetch Join: " + duration2 + "ms");
        System.out.println("성능 개선: " + (duration1 - duration2) + "ms 단축");
        System.out.println("성능 비율: Fetch Join이 약 " + String.format("%.1f", (double)duration1 / duration2) + "배 빠름");

        // then
        assertThat(totalMembers1).isEqualTo(totalMembers2);
        assertThat(duration2).isLessThan(duration1); // Fetch Join이 더 빨라야 함
    }


    @Test
    @DisplayName("성능 테스트 - 실시간 시간 측정 및 비교 (시각화)")
    void visualPerformanceComparison() {
        // given
        System.out.println("========== 대량 데이터 생성 (200 팀 x 5 회원 = 1000명) ==========");
        for (int i = 1; i <= 200; i++) {
            Team team = new Team("시각화테스트팀" + i);
            teamRepository.save(team);

            for (int j = 1; j <= 5; j++) {
                Member member = new Member("회원" + i + "-" + j);
                member.changeTeam(team);
                memberRepository.save(member);
            }

            if (i % 50 == 0) {
                System.out.println(i + "개 팀 생성 완료...");
            }
        }
        em.flush();
        em.clear();
        System.out.println("데이터 생성 완료!\n");

        // 1. N+1 문제
        long start1 = System.nanoTime();
        List<Team> teams1 = teamRepository.findAll();
        for (Team team : teams1) {
            team.getMembers().size();
        }
        long end1 = System.nanoTime();
        long duration1 = (end1 - start1) / 1_000_000; // 밀리초로 변환

        em.clear();

        // 2. Fetch Join
        long start2 = System.nanoTime();
        List<Team> teams2 = em.createQuery(
                "select distinct t from Team t join fetch t.members",
                Team.class
        ).getResultList();
        for (Team team : teams2) {
            team.getMembers().size();
        }
        long end2 = System.nanoTime();
        long duration2 = (end2 - start2) / 1_000_000;

        // 시각화 출력
        System.out.println("╔════════════════════════════════════════════════════════════════╗");
        System.out.println("║              N+1 문제 vs Fetch Join 성능 비교                 ║");
        System.out.println("╠════════════════════════════════════════════════════════════════╣");
        System.out.println("║  데이터: 200개 팀, 1000명 회원                                 ║");
        System.out.println("╠════════════════════════════════════════════════════════════════╣");

        System.out.println("║  [N+1 문제]                                                    ║");
        System.out.println("║  소요 시간: " + String.format("%-46s", duration1 + "ms") + "║");
        System.out.println("║  시간 막대: " + createBar(duration1, Math.max(duration1, duration2)) + "║");

        System.out.println("║                                                                ║");

        System.out.println("║  [Fetch Join]                                                  ║");
        System.out.println("║  소요 시간: " + String.format("%-46s", duration2 + "ms") + "║");
        System.out.println("║  시간 막대: " + createBar(duration2, Math.max(duration1, duration2)) + "║");

        System.out.println("╠════════════════════════════════════════════════════════════════╣");
        System.out.println("║  성능 개선: " + String.format("%-49s", (duration1 - duration2) + "ms 단축") + "║");
        System.out.println("║  개선 비율: " + String.format("%-49s", String.format("%.1f배 빠름", (double)duration1 / duration2)) + "║");
        System.out.println("╚════════════════════════════════════════════════════════════════╝");

        assertThat(teams1).hasSize(203);
        assertThat(teams2).hasSize(203);
    }

    private String createBar(long value, long max) {
        int barLength = 50;
        int filled = (int) ((double) value / max * barLength);
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < filled; i++) {
            bar.append("█");
        }
        for (int i = filled; i < barLength; i++) {
            bar.append("░");
        }
        return bar.toString();
    }
}
