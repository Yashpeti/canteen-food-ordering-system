package com.college.canteen.service;

import com.college.canteen.dto.OrderItemRequest;
import com.college.canteen.dto.OrderItemResponse;
import com.college.canteen.dto.OrderRequest;
import com.college.canteen.dto.OrderResponse;
import com.college.canteen.dto.OrderStatusRequest;
import com.college.canteen.dto.PaymentRequest;
import com.college.canteen.entity.AppUser;
import com.college.canteen.entity.Customer;
import com.college.canteen.entity.Food;
import com.college.canteen.entity.FoodOrder;
import com.college.canteen.entity.OrderItem;
import com.college.canteen.entity.OrderStatus;
import com.college.canteen.entity.Payment;
import com.college.canteen.entity.PaymentStatus;
import com.college.canteen.entity.Role;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.AppUserRepository;
import com.college.canteen.repository.FoodOrderRepository;
import com.college.canteen.repository.FoodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private final FoodOrderRepository foodOrderRepository;
    private final AppUserRepository appUserRepository;
    private final FoodRepository foodRepository;
    private final PaymentService paymentService;
    private final SmsService smsService;

    public OrderService(FoodOrderRepository foodOrderRepository,
                        AppUserRepository appUserRepository,
                        FoodRepository foodRepository,
                        PaymentService paymentService,
                        SmsService smsService) {
        this.foodOrderRepository = foodOrderRepository;
        this.appUserRepository = appUserRepository;
        this.foodRepository = foodRepository;
        this.paymentService = paymentService;
        this.smsService = smsService;
    }

    // Place a new order for the logged-in customer
    @Transactional
    public OrderResponse placeOrder(OrderRequest request, String email) {

        // 1. The customer is the logged-in user (not sent by the client)
        AppUser appUser = findUserOrThrow(email);
        Customer customer = appUser.getCustomer();
        if (customer == null) {
            throw new BadRequestException("Only customer accounts can place orders");
        }

        // 2. Create the order with date/time and starting status
        FoodOrder order = new FoodOrder();
        order.setCustomer(customer);
        order.setOrderDateTime(LocalDateTime.now());
        order.setStatus(OrderStatus.PENDING);

        // 3. Add every item and calculate the total
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.getItems()) {

            Food food = foodRepository.findById(itemRequest.getFoodId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Food not found with id: " + itemRequest.getFoodId()));

            if (!food.getAvailable()) {
                throw new BadRequestException("Food '" + food.getName() + "' is not available right now");
            }

            BigDecimal subtotal = food.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            OrderItem item = new OrderItem();
            item.setFood(food);
            item.setQuantity(itemRequest.getQuantity());
            item.setUnitPrice(food.getPrice());
            item.setSubtotal(subtotal);

            order.addItem(item);
            total = total.add(subtotal);
        }

        order.setTotalAmount(total);

        // 4. Every order starts with a PENDING payment
        paymentService.createPendingPayment(order);

        // 5. Save order (items and payment are saved automatically because of cascade)
        FoodOrder savedOrder = foodOrderRepository.save(order);

        notifyCustomer(savedOrder, "your order #" + savedOrder.getId() + " of Rs. "
                + savedOrder.getTotalAmount() + " has been placed. Please complete the payment.");
        return toResponse(savedOrder);
    }

    // Display orders: ADMIN sees all orders, a customer sees only their own
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders(String email) {
        AppUser appUser = findUserOrThrow(email);

        List<FoodOrder> orders;
        if (appUser.getRole() == Role.ADMIN) {
            orders = foodOrderRepository.findAll();
        } else if (appUser.getCustomer() != null) {
            orders = foodOrderRepository.findByCustomerId(appUser.getCustomer().getId());
        } else {
            orders = new ArrayList<>();
        }

        List<OrderResponse> responses = new ArrayList<>();
        for (FoodOrder order : orders) {
            responses.add(toResponse(order));
        }
        return responses;
    }

    // Search order by id (a customer can open only their own orders)
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id, String email) {
        AppUser appUser = findUserOrThrow(email);
        FoodOrder order = findOrderOrThrow(id);

        if (appUser.getRole() != Role.ADMIN && !isOwnOrder(appUser, order)) {
            throw new ResourceNotFoundException("Order not found with id: " + id);
        }
        return toResponse(order);
    }

    // A customer cancels his or her own order, but only while it is still PENDING
    @Transactional
    public OrderResponse cancelOrder(Long id, String email) {
        AppUser appUser = findUserOrThrow(email);
        FoodOrder order = findOrderOrThrow(id);

        if (!isOwnOrder(appUser, order)) {
            throw new ResourceNotFoundException("Order not found with id: " + id);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException(
                    "Only PENDING orders can be cancelled. This order is " + order.getStatus());
        }

        paymentService.refundIfPaid(order);
        order.setStatus(OrderStatus.CANCELLED);
        FoodOrder cancelledOrder = foodOrderRepository.save(order);
        sendCancelledSms(cancelledOrder);
        return toResponse(cancelledOrder);
    }

    // A customer pays for his or her own order (dummy payment)
    @Transactional
    public OrderResponse payOrder(Long id, PaymentRequest request, String email) {
        AppUser appUser = findUserOrThrow(email);
        FoodOrder order = findOrderOrThrow(id);

        if (!isOwnOrder(appUser, order)) {
            throw new ResourceNotFoundException("Order not found with id: " + id);
        }

        paymentService.processPayment(order, request);
        FoodOrder savedOrder = foodOrderRepository.save(order);

        if (isPaid(savedOrder)) {
            sendPaymentReceivedSms(savedOrder);
        }
        return toResponse(savedOrder);
    }

    // ADMIN confirms that the money was received at the counter
    @Transactional
    public OrderResponse markPaymentReceived(Long id) {
        FoodOrder order = findOrderOrThrow(id);
        paymentService.markCashReceived(order);
        FoodOrder savedOrder = foodOrderRepository.save(order);
        sendPaymentReceivedSms(savedOrder);
        return toResponse(savedOrder);
    }

    // Maintain order status (ADMIN only - checked in SecurityConfig)
    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatusRequest request) {
        FoodOrder order = findOrderOrThrow(id);

        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Order is already " + order.getStatus() + " and cannot be changed");
        }

        OrderStatus newStatus = request.getStatus();

        if (newStatus == OrderStatus.COMPLETED) {
            paymentService.requirePaidBeforeCompletion(order);
        }
        if (newStatus == OrderStatus.CANCELLED) {
            paymentService.refundIfPaid(order);
        }

        order.setStatus(newStatus);
        FoodOrder updatedOrder = foodOrderRepository.save(order);

        // Tell the customer by SMS
        if (newStatus == OrderStatus.PREPARING) {
            notifyCustomer(updatedOrder, "your order #" + updatedOrder.getId() + " is now being prepared.");
        }
        if (newStatus == OrderStatus.COMPLETED) {
            sendOrderReadySms(updatedOrder);      // COMPLETED means the food is ready
        }
        if (newStatus == OrderStatus.CANCELLED) {
            sendCancelledSms(updatedOrder);
        }
        return toResponse(updatedOrder);
    }

    // ---------- private helper methods ----------

    // Sends one SMS to the customer of the order ("Hi <name>, <text>")
    private void notifyCustomer(FoodOrder order, String text) {
        Customer customer = order.getCustomer();
        if (customer.getPhone() == null || customer.getPhone().isBlank()) {
            return;     // no phone number, no SMS
        }
        String message = "Hi " + customer.getName() + ", " + text;
        smsService.sendSms("+91" + customer.getPhone(), message, order.getId());
    }

    private void sendOrderReadySms(FoodOrder order) {
        notifyCustomer(order, "your order #" + order.getId()
                + " is ready for pickup at the college canteen. Total Rs. " + order.getTotalAmount()
                + ". Thank you!");
    }

    private void sendPaymentReceivedSms(FoodOrder order) {
        Payment payment = order.getPayment();
        notifyCustomer(order, "we received your payment of Rs. " + order.getTotalAmount()
                + " for order #" + order.getId() + ". Transaction id: " + payment.getTransactionId() + ".");
    }

    private void sendCancelledSms(FoodOrder order) {
        String text = "your order #" + order.getId() + " has been cancelled.";
        Payment payment = order.getPayment();
        if (payment != null && payment.getStatus() == PaymentStatus.REFUNDED) {
            text = text + " Rs. " + order.getTotalAmount() + " will be refunded to you.";
        }
        notifyCustomer(order, text);
    }

    private boolean isPaid(FoodOrder order) {
        return order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID;
    }

    private AppUser findUserOrThrow(String email) {
        return appUserRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private FoodOrder findOrderOrThrow(Long id) {
        return foodOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
    }

    // True when the order belongs to the customer linked to this login
    private boolean isOwnOrder(AppUser appUser, FoodOrder order) {
        return appUser.getCustomer() != null
                && order.getCustomer().getId().equals(appUser.getCustomer().getId());
    }

    private OrderResponse toResponse(FoodOrder order) {
        List<OrderItemResponse> itemResponses = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            itemResponses.add(new OrderItemResponse(
                    item.getFood().getId(),
                    item.getFood().getName(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal()));
        }

        Payment payment = order.getPayment();
        String paymentStatus = payment == null ? null : payment.getStatus().name();
        String paymentMethod = payment == null || payment.getMethod() == null ? null : payment.getMethod().name();
        String transactionId = payment == null ? null : payment.getTransactionId();

        return new OrderResponse(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getOrderDateTime(),
                order.getStatus(),
                order.getTotalAmount(),
                paymentStatus,
                paymentMethod,
                transactionId,
                itemResponses);
    }
}
