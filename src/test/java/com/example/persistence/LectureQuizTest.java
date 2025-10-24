package com.example.persistence;

import com.example.persistence.entity.Member;
import com.example.persistence.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class LectureQuizTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("강의 자료 문제 1: 영속성 컨텍스트 - 1차 캐시와 변경 감지")
    void lectureQuestion1() {
        // given & when
        Member member = new Member("회원1");
        em.persist(member);

        member.setName("회원2");

        Member findMember = em.find(Member.class, member.getId());
        System.out.println("findMember.getName() = " + findMember.getName());

        // then
        // 1. persist 후 member는 영속 상태
        // 2. 이름을 "회원2"로 변경
        // 3. find 시 1차 캐시에서 같은 인스턴스 반환
        // 4. 따라서 변경된 이름 "회원2" 출력
        assertThat(findMember.getName()).isEqualTo("회원2");
        assertThat(findMember).isSameAs(member); // 같은 인스턴스
    }

    @Test
    @DisplayName("강의 자료 해설 - 1차 캐시로 동일한 인스턴스 반환")
    void lectureQuestion1Explanation() {
        // given
        Member member = new Member("회원1");
        memberRepository.save(member);

        // when
        System.out.println("========== 이름 변경 ==========");
        member.setName("회원2");

        System.out.println("========== find 호출 (1차 캐시에서 조회) ==========");
        Member findMember = memberRepository.findById(member.getId()).orElseThrow();

        // then
        System.out.println("member == findMember: " + (member == findMember));
        System.out.println("findMember.getName(): " + findMember.getName());

        assertThat(member).isSameAs(findMember);
        assertThat(findMember.getName()).isEqualTo("회원2");
    }

    @Test
    @DisplayName("추가 예제 - flush 후에도 1차 캐시는 유지됨")
    void flushDoesNotClearPersistenceContext() {
        // given
        Member member = new Member("회원1");
        memberRepository.save(member);

        // when
        System.out.println("========== flush 호출 ==========");
        em.flush(); // DB에 반영

        System.out.println("========== flush 후 변경 ==========");
        member.setName("회원2");

        System.out.println("========== find 호출 ==========");
        Member findMember = memberRepository.findById(member.getId()).orElseThrow();

        // then
        assertThat(findMember.getName()).isEqualTo("회원2");
        assertThat(member).isSameAs(findMember); // 여전히 같은 인스턴스
    }

    @Test
    @DisplayName("추가 예제 - clear 후에는 새로운 인스턴스 조회")
    void clearRemovesFromPersistenceContext() {
        // given
        Member member = new Member("회원1");
        memberRepository.save(member);

        Long memberId = member.getId();
        String originalName = member.getName();

        // when
        System.out.println("========== clear 호출 ==========");
        em.clear(); // 영속성 컨텍스트 초기화

        System.out.println("========== find 호출 (DB에서 조회) ==========");
        Member findMember = memberRepository.findById(memberId).orElseThrow();

        // then
        assertThat(findMember.getName()).isEqualTo(originalName);
        assertThat(member).isNotSameAs(findMember); // 다른 인스턴스
    }

}
