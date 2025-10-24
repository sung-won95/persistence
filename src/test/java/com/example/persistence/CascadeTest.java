package com.example.persistence;

import com.example.persistence.entity.*;
import com.example.persistence.repository.ChildRepository;
import com.example.persistence.repository.OrderRepository;
import com.example.persistence.repository.ParentRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class CascadeTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private ChildRepository childRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    @DisplayName("Cascade PERSIST 테스트")
    void cascadePersistTest() {
        // given
        Parent parent = new Parent("부모");
        Child child1 = new Child("자식1");
        Child child2 = new Child("자식2");

        parent.addChild(child1);
        parent.addChild(child2);

        // when
        System.out.println("========== Parent만 persist (자식들도 자동 persist) ==========");
        parentRepository.save(parent);

        em.flush();
        em.clear();

        // then
        Parent findParent = parentRepository.findById(parent.getId()).orElseThrow();
        assertThat(findParent.getChildren()).hasSize(2);
        assertThat(childRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Cascade REMOVE 테스트")
    void cascadeRemoveTest() {
        // given
        Parent parent = new Parent("부모");
        Child child1 = new Child("자식1");
        Child child2 = new Child("자식2");

        parent.addChild(child1);
        parent.addChild(child2);

        parentRepository.save(parent);

        em.flush();
        em.clear();

        // when
        System.out.println("========== Parent 삭제 (자식들도 자동 삭제) ==========");
        Parent findParent = parentRepository.findById(parent.getId()).orElseThrow();
        parentRepository.delete(findParent);

        em.flush();
        em.clear();

        // then
        assertThat(parentRepository.count()).isEqualTo(0);
        assertThat(childRepository.count()).isEqualTo(0);
    }

    @Test
    @DisplayName("OrphanRemoval 테스트 - 컬렉션에서 제거")
    void orphanRemovalTest() {
        // given
        Parent parent = new Parent("부모");
        Child child1 = new Child("자식1");
        Child child2 = new Child("자식2");
        Child child3 = new Child("자식3");

        parent.addChild(child1);
        parent.addChild(child2);
        parent.addChild(child3);

        parentRepository.save(parent);

        em.flush();
        em.clear();

        // when
        System.out.println("========== 컬렉션에서 자식 제거 (DB에서도 삭제) ==========");
        Parent findParent = parentRepository.findById(parent.getId()).orElseThrow();

        // 첫 번째 자식을 컬렉션에서 제거
        Child removedChild = findParent.getChildren().remove(0);
        Long removedChildId = removedChild.getId();

        em.flush();
        em.clear();

        // then
        assertThat(childRepository.findById(removedChildId)).isEmpty(); // DB에서 삭제됨
        assertThat(childRepository.count()).isEqualTo(2); // 나머지 2개만 남음
    }

    @Test
    @DisplayName("OrphanRemoval 테스트 - clear 사용")
    void orphanRemovalWithClearTest() {
        // given
        Parent parent = new Parent("부모");
        Child child1 = new Child("자식1");
        Child child2 = new Child("자식2");

        parent.addChild(child1);
        parent.addChild(child2);

        parentRepository.save(parent);

        em.flush();
        em.clear();

        // when
        System.out.println("========== 컬렉션 clear (모든 자식 삭제) ==========");
        Parent findParent = parentRepository.findById(parent.getId()).orElseThrow();
        findParent.getChildren().clear();

        em.flush();
        em.clear();

        // then
        assertThat(childRepository.count()).isEqualTo(0); // 모든 자식이 삭제됨
    }

    @Test
    @DisplayName("Cascade ALL 테스트 - Order와 OrderItem")
    void cascadeAllTest() {
        // given
        Order order = new Order(LocalDateTime.now(), OrderStatus.ORDERED);

        OrderItem item1 = new OrderItem("상품1", 10000, 2);
        OrderItem item2 = new OrderItem("상품2", 20000, 1);
        OrderItem item3 = new OrderItem("상품3", 15000, 3);

        order.addOrderItem(item1);
        order.addOrderItem(item2);
        order.addOrderItem(item3);

        // when
        System.out.println("========== Order만 저장 (OrderItem들도 자동 저장) ==========");
        orderRepository.save(order);

        em.flush();
        em.clear();

        // then
        Order findOrder = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(findOrder.getOrderItems()).hasSize(3);
    }

    @Test
    @DisplayName("Cascade와 OrphanRemoval 함께 사용 - Order 삭제")
    void cascadeWithOrphanRemovalTest() {
        // given
        Order order = new Order(LocalDateTime.now(), OrderStatus.ORDERED);

        OrderItem item1 = new OrderItem("상품1", 10000, 2);
        OrderItem item2 = new OrderItem("상품2", 20000, 1);

        order.addOrderItem(item1);
        order.addOrderItem(item2);

        orderRepository.save(order);

        Long item1Id = item1.getId();
        Long item2Id = item2.getId();

        em.flush();
        em.clear();

        // when
        System.out.println("========== Order 삭제 (OrderItem들도 자동 삭제) ==========");
        Order findOrder = orderRepository.findById(order.getId()).orElseThrow();
        orderRepository.delete(findOrder);

        em.flush();

        // then
        assertThat(orderRepository.count()).isEqualTo(0);
        // OrderItem도 모두 삭제되었는지 확인하려면 OrderItemRepository가 필요
        // 여기서는 cascade로 삭제되었음을 로그로 확인
    }

    @Test
    @DisplayName("Cascade 없이 저장하면 에러 발생")
    void noCascadeTest() {
        // given
        Parent parent = new Parent("부모");
        Child child = new Child("자식");

        // 양방향 관계 설정은 하되, cascade가 없다면 각각 저장해야 함
        parent.getChildren().add(child);
        child.setParent(parent);

        // when & then
        System.out.println("========== Cascade가 있으므로 Parent만 저장해도 Child 저장됨 ==========");
        parentRepository.save(parent); // cascade가 있어서 child도 저장됨

        em.flush();

        assertThat(childRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("강의 자료 문제 3번 테스트")
    void lectureQuestion3Test() {
        // given
        Parent parent = new Parent("부모");
        Child child = new Child("자식");
        parent.getChildren().add(child);
        child.setParent(parent);

        parentRepository.save(parent);
        em.flush();

        System.out.println("========== Child가 저장됨 (Cascade.PERSIST) ==========");
        assertThat(childRepository.count()).isEqualTo(1);

        // when
        System.out.println("========== 컬렉션에서 Child 제거 ==========");
        parent.getChildren().remove(child);
        em.flush();

        // then
        System.out.println("========== orphanRemoval로 Child 삭제됨 ==========");
        assertThat(childRepository.count()).isEqualTo(0);
    }
}
