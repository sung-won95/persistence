package com.example.persistence;

import com.example.persistence.entity.Member;
import com.example.persistence.entity.Team;
import com.example.persistence.repository.MemberRepository;
import com.example.persistence.repository.TeamRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class PersistenceContextTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Test
    @DisplayName("1차 캐시 테스트")
    void firstCacheTest() {
        // given
        Team team = new Team("팀A");
        teamRepository.save(team);

        Member member = new Member("회원1");
        member.changeTeam(team);
        memberRepository.save(member);

        em.flush();
        em.clear();

        // when
        System.out.println("========== 첫 번째 조회 ==========");
        Member findMember1 = memberRepository.findById(member.getId()).orElseThrow();

        System.out.println("========== 두 번째 조회 (1차 캐시에서 조회) ==========");
        Member findMember2 = memberRepository.findById(member.getId()).orElseThrow();

        // then
        assertThat(findMember1).isSameAs(findMember2);
        System.out.println("두 객체가 동일함: " + (findMember1 == findMember2));
    }

    @Test
    @DisplayName("동일성 보장 테스트")
    void identityTest() {
        // given
        Member member = new Member("회원1");
        memberRepository.save(member);

        // when
        Member findMember1 = memberRepository.findById(member.getId()).orElseThrow();
        Member findMember2 = memberRepository.findById(member.getId()).orElseThrow();

        // then
        assertThat(findMember1).isSameAs(findMember2);
        assertThat(findMember1 == findMember2).isTrue();
        System.out.println("동일성 보장: " + (findMember1 == findMember2));
    }

    @Test
    @Transactional
    @DisplayName("쓰기 지연 테스트")
    void writeBehindTest() {
        // given
//        em.setFlushMode(FlushModeType.COMMIT);

        Member member1 = new Member("회원1");
        Member member2 = new Member("회원2");
        Member member3 = new Member("회원3");

        System.out.println("========== persist 호출 시작 ==========");

        // when
        memberRepository.save(member1);
//        em.persist(member1);
        System.out.println("member1 persist 완료");

        memberRepository.save(member2);
//        em.persist(member2);
        System.out.println("member2 persist 완료");

        memberRepository.save(member3);
//        em.persist(member3);
        System.out.println("member3 persist 완료");

        System.out.println("========== flush 호출 (실제 DB에 INSERT) ==========");
        em.flush();

        // then
        assertThat(memberRepository.count()).isEqualTo(3);
    }

    @Test
    @Transactional
    @DisplayName("변경 감지(Dirty Checking) 테스트")
    void dirtyCheckingTest() {
        // given
        Member member = new Member("회원1", 20);
        memberRepository.save(member);

        em.flush();
        em.clear();

        // when
        System.out.println("========== 엔티티 조회 ==========");
        Member findMember = memberRepository.findById(member.getId()).orElseThrow();

        System.out.println("========== 엔티티 수정 (update 메서드 호출 없음!) ==========");
        findMember.setName("변경된이름");
        findMember.setAge(30);

        System.out.println("========== flush 호출 (자동으로 UPDATE 쿼리 실행) ==========");
        em.flush();

        // then
        em.clear();
        Member updatedMember = memberRepository.findById(member.getId()).orElseThrow();
        assertThat(updatedMember.getName()).isEqualTo("변경된이름");
        assertThat(updatedMember.getAge()).isEqualTo(30);
    }

    @Test
    @Transactional
    @DisplayName("준영속 상태에서는 Dirty Checking 동작하지 않음")
    void detachedDirtyCheckingTest() {
        // given
        Member member = new Member("회원1", 20);
        memberRepository.save(member);

        em.flush();
        em.clear();

        // when
        Member findMember = memberRepository.findById(member.getId()).orElseThrow();

        System.out.println("========== 준영속 상태로 전환 ==========");
        em.detach(findMember);

        System.out.println("========== 준영속 상태에서 엔티티 수정 ==========");
        findMember.setName("변경된이름");
        findMember.setAge(30);

        em.flush();

        // then
        em.clear();
        Member notUpdatedMember = memberRepository.findById(member.getId()).orElseThrow();
        assertThat(notUpdatedMember.getName()).isEqualTo("회원1"); // 변경되지 않음
        assertThat(notUpdatedMember.getAge()).isEqualTo(20); // 변경되지 않음
    }

    @Test
    @DisplayName("플러시 테스트 - 영속성 컨텍스트는 비워지지 않음")
    void flushTest() {
        // given
        Member member = new Member("회원1");
        memberRepository.save(member);

        System.out.println("========== 강제 flush ==========");
        em.flush(); // INSERT 쿼리 실행

        System.out.println("========== flush 후에도 영속 상태 유지 ==========");
        member.setName("변경된이름"); // Dirty Checking 동작

        // when
        em.flush();

        // then
        em.clear();
        Member updatedMember = memberRepository.findById(member.getId()).orElseThrow();
        assertThat(updatedMember.getName()).isEqualTo("변경된이름");
    }
}
