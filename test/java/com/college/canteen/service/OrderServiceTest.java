package com.college.canteen.service;

import com.college.canteen.dto.OrderItemRequest;
import com.college.canteen.dto.OrderRequest;
import com.college.canteen.dto.OrderResponse;
import com.college.canteen.dto.OrderStatusRequest;
import com.college.canteen.entity.AppUser;
import com.college.canteen.entity.Customer;
import com.college.canteen.entity.Food;
import com.college.canteen.entity.FoodOrder;
import com.college.canteen.entity.OrderStatus;
import com.college.canteen.entity.Payment;
import com.college.canteen.entity.PaymentStatus;
import com.college.canteen.entity.Role;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.AppUserRepository;
import com.college.canteen.repository.FoodOrderRepository;
import com.college.canteen.repository.FoodRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Unit tests for OrderService. The database is replaced by Mockito mocks,
// so MySQL does not need to be running.
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private FoodOrderRepository foodOrderRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private FoodRepository foodRepository;

    @Mock
    private SmsService smsService;

    // real PaymentService (it has no database or other dependency)
    @Spy
    private PaymentService paymentService = new PaymentService();

    @InjectMocks
    private OrderService orderService;

    private static final String EMAIL = "rahul@example.com";

    private AppUser customerUser;

    @BeforeEach
    void setUp() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Rahul Sharma");
        customer.setPhone("9876543210");

        customerUser = new AppUser();
        customerUser.setEmail(EMAIL);
        customerUser.setRole(Role.USER);
        customerUser.setCustomer(customer);
    }

    // ---------- helper methods ----------

    private Food createFood(Long id, String name, String price, boolean available) {
        Food food = new Food();
        food.setId(id);
        food.setName(name);
        food.setPrice(new BigDecimal(price));
        food.setAvailable(available);
        return food;
    }

    private OrderItemRequest createItem(Long foodId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setFoodId(foodId);
        item.setQuantity(quantity);
        return item;
    }

    private FoodOrder createOrder(Long id, Long ownerCustomerId, OrderStatus status) {
        Customer owner = new Customer();
        owner.setId(ownerCustomerId);
        owner.setName("Owner");

        FoodOrder order = new FoodOrder();
        order.setId(id);
        order.setCustomer(owner);
        order.setStatus(status);
        order.setTotalAmount(new BigDecimal("40.00"));
        return order;
    }

    // ---------- tests ----------

    @Test
    void placeOrder_calculatesTotalAutomatically() {
        Food sandwich = createFood(1L, "Veg Sandwich", "40.00", true);
        Food samosa = createFood(3L, "Samosa", "15.00", true);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodRepository.findById(1L)).thenReturn(Optional.of(sandwich));
        when(foodRepository.findById(3L)).thenReturn(Optional.of(samosa));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(createItem(1L, 2), createItem(3L, 4)));

        OrderResponse response = orderService.placeOrder(request, EMAIL);

        // 2 x 40 + 4 x 15 = 140
        assertEquals(0, new BigDecimal("140.00").compareTo(response.getTotalAmount()));
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(2, response.getItems().size());
        assertEquals("PENDING", response.getPaymentStatus());   // every new order starts with a pending payment
    }

    @Test
    void placeOrder_rejectsUnavailableFood() {
        Food coffee = createFood(4L, "Cold Coffee", "50.00", false);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodRepository.findById(4L)).thenReturn(Optional.of(coffee));

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(createItem(4L, 1)));

        assertThrows(BadRequestException.class, () -> orderService.placeOrder(request, EMAIL));
    }

    @Test
    void placeOrder_rejectsUnknownFood() {
        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodRepository.findById(99L)).thenReturn(Optional.empty());

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(createItem(99L, 1)));

        assertThrows(ResourceNotFoundException.class, () -> orderService.placeOrder(request, EMAIL));
    }

    @Test
    void cancelOrder_worksForOwnPendingOrder() {
        FoodOrder order = createOrder(10L, 1L, OrderStatus.PENDING);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodOrderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderResponse response = orderService.cancelOrder(10L, EMAIL);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
    }

    @Test
    void cancelOrder_failsWhenOrderIsAlreadyPreparing() {
        FoodOrder order = createOrder(10L, 1L, OrderStatus.PREPARING);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodOrderRepository.findById(10L)).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.cancelOrder(10L, EMAIL));
    }

    @Test
    void cancelOrder_failsForAnotherCustomersOrder() {
        FoodOrder order = createOrder(11L, 2L, OrderStatus.PENDING);   // belongs to customer 2

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodOrderRepository.findById(11L)).thenReturn(Optional.of(order));

        assertThrows(ResourceNotFoundException.class, () -> orderService.cancelOrder(11L, EMAIL));
    }

    @Test
    void updateOrderStatus_failsWhenOrderIsCompleted() {
        FoodOrder order = createOrder(12L, 1L, OrderStatus.COMPLETED);

        when(foodOrderRepository.findById(12L)).thenReturn(Optional.of(order));

        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.PREPARING);

        assertThrows(BadRequestException.class, () -> orderService.updateOrderStatus(12L, request));
    }

    @Test
    void cancelOrder_refundsAPaidOrder() {
        FoodOrder order = createOrder(13L, 1L, OrderStatus.PENDING);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        order.attachPayment(payment);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodOrderRepository.findById(13L)).thenReturn(Optional.of(order));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderResponse response = orderService.cancelOrder(13L, EMAIL);

        assertEquals("REFUNDED", response.getPaymentStatus());
    }

    @Test
    void updateOrderStatus_completedSendsReadySms() {
        FoodOrder order = createOrder(14L, 1L, OrderStatus.PREPARING);
        order.getCustomer().setPhone("9876543210");
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        order.attachPayment(payment);

        when(foodOrderRepository.findById(14L)).thenReturn(Optional.of(order));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.COMPLETED);

        OrderResponse response = orderService.updateOrderStatus(14L, request);

        assertEquals(OrderStatus.COMPLETED, response.getStatus());
        verify(smsService).sendSms(eq("+919876543210"), anyString(), eq(14L));
    }

    @Test
    void updateOrderStatus_completedFailsWhenPaymentIsPending() {
        FoodOrder order = createOrder(15L, 1L, OrderStatus.PREPARING);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PENDING);
        order.attachPayment(payment);

        when(foodOrderRepository.findById(15L)).thenReturn(Optional.of(order));

        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.COMPLETED);

        assertThrows(BadRequestException.class, () -> orderService.updateOrderStatus(15L, request));
        verifyNoInteractions(smsService);   // no SMS is sent when the order is not completed
    }

    @Test
    void placeOrder_sendsOrderPlacedSms() {
        Food sandwich = createFood(1L, "Veg Sandwich", "40.00", true);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodRepository.findById(1L)).thenReturn(Optional.of(sandwich));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(createItem(1L, 1)));

        orderService.placeOrder(request, EMAIL);

        verify(smsService).sendSms(eq("+919876543210"), contains("has been placed"), any());
    }

    @Test
    void updateOrderStatus_preparingSendsSms() {
        FoodOrder order = createOrder(16L, 1L, OrderStatus.PENDING);
        order.getCustomer().setPhone("9876543210");

        when(foodOrderRepository.findById(16L)).thenReturn(Optional.of(order));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.PREPARING);

        orderService.updateOrderStatus(16L, request);

        verify(smsService).sendSms(eq("+919876543210"), contains("being prepared"), eq(16L));
    }

    @Test
    void cancelOrder_sendsCancelledSmsWithRefundInfo() {
        FoodOrder order = createOrder(17L, 1L, OrderStatus.PENDING);
        order.getCustomer().setPhone("9876543210");
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        order.attachPayment(payment);

        when(appUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(customerUser));
        when(foodOrderRepository.findById(17L)).thenReturn(Optional.of(order));
        when(foodOrderRepository.save(any(FoodOrder.class))).thenAnswer(call -> call.getArgument(0));

        orderService.cancelOrder(17L, EMAIL);

        verify(smsService).sendSms(eq("+919876543210"), contains("refunded"), eq(17L));
    }
}
