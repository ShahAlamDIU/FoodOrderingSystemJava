import java.util.*;

// ------------------------- Helper -------------------------
class Utils {
    static String getCurrentTime() {
        return new Date().toString();
    }
}

// ------------------------- Coupon -------------------------
class Coupon {
    String code;
    String description;
    double discountValue;   // percentage or fixed amount
    boolean isPercentage;
    double minOrderValue;
    boolean isActive;

    Coupon(String code, String desc, double val, boolean percent, double minVal) {
        this.code = code;
        this.description = desc;
        this.discountValue = val;
        this.isPercentage = percent;
        this.minOrderValue = minVal;
        this.isActive = true;
    }

    double applyDiscount(double total) {
        if (!isActive || total < minOrderValue) return total;
        if (isPercentage) {
            return total * (1.0 - discountValue / 100.0);
        } else {
            double newTotal = total - discountValue;
            return Math.max(newTotal, 0);
        }
    }
}

// ------------------------- Menu Item -------------------------
class MenuItem {
    int id;
    String name;
    double price;
    String category;

    MenuItem(int id, String name, double price, String category) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
    }
}

// ------------------------- Restaurant -------------------------
class Restaurant {
    int id;
    String name;
    String cuisine;
    List<MenuItem> menu = new ArrayList<>();
    double rating;

    Restaurant(int id, String name, String cuisine, double rating) {
        this.id = id;
        this.name = name;
        this.cuisine = cuisine;
        this.rating = rating;
    }

    void addMenuItem(MenuItem item) {
        menu.add(item);
    }

    void displayMenu() {
        System.out.println("\n--- Menu for " + name + " (" + cuisine + ") ---");
        for (MenuItem item : menu) {
            System.out.printf("  [%d] %s - $%.2f (%s)\n", item.id, item.name, item.price, item.category);
        }
    }
}

// ------------------------- Payment (Polymorphism) -------------------------
interface Payment {
    boolean processPayment(double amount);
}

class CashPayment implements Payment {
    public boolean processPayment(double amount) {
        System.out.printf("Processing cash payment of $%.2f ...\n", amount);
        System.out.println("Payment successful (cash assumed received).");
        return true;
    }
}

class CardPayment implements Payment {
    private String cardNumber;
    private String cardHolder;

    CardPayment(String cardNumber, String cardHolder) {
        this.cardNumber = cardNumber;
        this.cardHolder = cardHolder;
    }

    public boolean processPayment(double amount) {
        System.out.printf("Processing card payment of $%.2f for %s ...\n", amount, cardHolder);
        System.out.println("Card payment approved.");
        return true;
    }
}

// ------------------------- Order Status -------------------------
enum OrderStatus {
    PENDING, PREPARING, OUT_FOR_DELIVERY, DELIVERED
}

class Order {
    int orderId;
    int customerId;
    Restaurant restaurant;
    List<MenuItemQuantity> items = new ArrayList<>();
    double originalTotal;
    double finalTotal;
    String couponApplied;
    OrderStatus status;
    String orderTime;

    static class MenuItemQuantity {
        MenuItem item;
        int quantity;
        MenuItemQuantity(MenuItem item, int qty) { this.item = item; this.quantity = qty; }
    }

    Order(int orderId, int customerId, Restaurant restaurant) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.restaurant = restaurant;
        this.originalTotal = 0;
        this.finalTotal = 0;
        this.status = OrderStatus.PENDING;
        this.orderTime = Utils.getCurrentTime();
    }

    void addItem(MenuItem item, int qty) {
        items.add(new MenuItemQuantity(item, qty));
        originalTotal += item.price * qty;
    }

    void applyCoupon(Coupon coupon) {
        finalTotal = coupon.applyDiscount(originalTotal);
        couponApplied = coupon.code;
    }

    void computeFinalTotal() {
        if (couponApplied == null || couponApplied.isEmpty())
            finalTotal = originalTotal;
    }

    boolean pay(Payment paymentMethod) {
        computeFinalTotal();
        return paymentMethod.processPayment(finalTotal);
    }

    void displayOrder() {
        System.out.println("\n===== Order #" + orderId + " =====");
        System.out.println("Restaurant: " + restaurant.name);
        System.out.println("Time: " + orderTime);
        System.out.println("Items:");
        for (MenuItemQuantity mq : items) {
            System.out.printf("  - %s x%d = $%.2f\n", mq.item.name, mq.quantity, mq.item.price * mq.quantity);
        }
        System.out.printf("Original total: $%.2f\n", originalTotal);
        if (couponApplied != null && !couponApplied.isEmpty())
            System.out.println("Coupon applied: " + couponApplied);
        System.out.printf("Final total: $%.2f\n", finalTotal);
        System.out.println("Status: " + status);
    }
}

// ------------------------- User (Abstract) -------------------------
abstract class User {
    protected int id;
    protected String name;
    protected String email;

    User(int id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    abstract void showMenu();
    int getId() { return id; }
    String getName() { return name; }
}

// ------------------------- Customer -------------------------
class Customer extends User {
    private List<Order> orderHistory = new ArrayList<>();

    Customer(int id, String name, String email) {
        super(id, name, email);
    }

    void placeOrder(List<Restaurant> restaurants, List<Order> allOrders, List<Coupon> coupons, int[] nextOrderId, Scanner sc) {
        System.out.println("\n--- Available Restaurants ---");
        for (Restaurant r : restaurants) {
            System.out.printf("[%d] %s (%s) - Rating: %.1f\n", r.id, r.name, r.cuisine, r.rating);
        }
        System.out.print("Enter restaurant ID: ");
        int restId = sc.nextInt();
        Restaurant selectedRest = null;
        for (Restaurant r : restaurants) {
            if (r.id == restId) { selectedRest = r; break; }
        }
        if (selectedRest == null) {
            System.out.println("Restaurant not found.");
            return;
        }

        Order newOrder = new Order(nextOrderId[0]++, this.id, selectedRest);
        int choice;
        do {
            selectedRest.displayMenu();
            System.out.print("Enter menu item ID to add (0 to finish): ");
            choice = sc.nextInt();
            if (choice != 0) {
                MenuItem selectedItem = null;
                for (MenuItem item : selectedRest.menu) {
                    if (item.id == choice) { selectedItem = item; break; }
                }
                if (selectedItem != null) {
                    System.out.print("Quantity: ");
                    int qty = sc.nextInt();
                    newOrder.addItem(selectedItem, qty);
                    System.out.println("Item added.");
                } else {
                    System.out.println("Invalid item ID.");
                }
            }
        } while (choice != 0);

        // apply coupon
        System.out.print("Do you have a coupon? (y/n): ");
        String hasCoupon = sc.next();
        if (hasCoupon.equalsIgnoreCase("y")) {
            System.out.print("Enter coupon code: ");
            String code = sc.next();
            Coupon found = null;
            for (Coupon c : coupons) {
                if (c.code.equals(code) && c.isActive) { found = c; break; }
            }
            if (found != null) {
                newOrder.applyCoupon(found);
                System.out.printf("Coupon applied! New total: $%.2f\n", newOrder.finalTotal);
            } else {
                System.out.println("Invalid or inactive coupon.");
                newOrder.computeFinalTotal();
            }
        } else {
            newOrder.computeFinalTotal();
        }

        // payment
        System.out.print("Select payment method: 1. Cash  2. Card: ");
        int payChoice = sc.nextInt();
        Payment payment = null;
        if (payChoice == 1) {
            payment = new CashPayment();
        } else {
            System.out.print("Enter card number: ");
            String cardNum = sc.next();
            System.out.print("Enter card holder name: ");
            sc.nextLine();
            String holder = sc.nextLine();
            payment = new CardPayment(cardNum, holder);
        }

        if (newOrder.pay(payment)) {
            orderHistory.add(newOrder);
            allOrders.add(newOrder);
            System.out.println("Order placed successfully! Order ID: " + newOrder.orderId);
        } else {
            System.out.println("Payment failed. Order not placed.");
        }
    }

    void trackMyOrders() {
        if (orderHistory.isEmpty()) {
            System.out.println("No orders found.");
            return;
        }
        for (Order o : orderHistory) {
            o.displayOrder();
            System.out.println("------------------------");
        }
    }

    @Override
    void showMenu() {
        System.out.println("\n--- Customer Menu ---");
        System.out.println("1. Place Order");
        System.out.println("2. Track My Orders");
        System.out.println("3. Logout");
    }
}

// ------------------------- Admin -------------------------
class Admin extends User {
    Admin(int id, String name, String email) {
        super(id, name, email);
    }

    void addRestaurant(List<Restaurant> restaurants, int[] nextRestId, Scanner sc) {
        System.out.print("Enter restaurant name: ");
        sc.nextLine();
        String name = sc.nextLine();
        System.out.print("Enter cuisine type: ");
        String cuisine = sc.nextLine();
        System.out.print("Enter rating (0-5): ");
        double rating = sc.nextDouble();
        restaurants.add(new Restaurant(nextRestId[0]++, name, cuisine, rating));
        System.out.println("Restaurant added.");
    }

    void addMenuItem(List<Restaurant> restaurants, Scanner sc) {
        System.out.print("Enter restaurant ID: ");
        int restId = sc.nextInt();
        Restaurant target = null;
        for (Restaurant r : restaurants) {
            if (r.id == restId) { target = r; break; }
        }
        if (target == null) {
            System.out.println("Restaurant not found.");
            return;
        }
        System.out.print("Enter item ID: ");
        int itemId = sc.nextInt();
        System.out.print("Enter item name: ");
        sc.nextLine();
        String name = sc.nextLine();
        System.out.print("Enter price: ");
        double price = sc.nextDouble();
        System.out.print("Enter category (e.g., Appetizer, Main, Dessert): ");
        String category = sc.next();
        target.addMenuItem(new MenuItem(itemId, name, price, category));
        System.out.println("Menu item added.");
    }

    void viewAllOrders(List<Order> allOrders) {
        if (allOrders.isEmpty()) {
            System.out.println("No orders placed yet.");
            return;
        }
        for (Order o : allOrders) {
            o.displayOrder();
            System.out.println("------------------------");
        }
    }

    void updateOrderStatus(List<Order> allOrders, Scanner sc) {
        System.out.print("Enter order ID to update status: ");
        int oid = sc.nextInt();
        Order target = null;
        for (Order o : allOrders) {
            if (o.orderId == oid) { target = o; break; }
        }
        if (target == null) {
            System.out.println("Order not found.");
            return;
        }
        System.out.println("Current status: " + target.status);
        System.out.print("Select new status: 0.Pending 1.Preparing 2.Out for Delivery 3.Delivered: ");
        int stat = sc.nextInt();
        switch (stat) {
            case 0: target.status = OrderStatus.PENDING; break;
            case 1: target.status = OrderStatus.PREPARING; break;
            case 2: target.status = OrderStatus.OUT_FOR_DELIVERY; break;
            case 3: target.status = OrderStatus.DELIVERED; break;
            default: System.out.println("Invalid status.");
        }
    }

    void manageCoupons(List<Coupon> coupons, Scanner sc) {
        System.out.println("\n--- Coupon Management ---");
        System.out.println("1. Add new coupon");
        System.out.println("2. List all coupons");
        System.out.println("3. Deactivate coupon");
        System.out.print("Choice: ");
        int choice = sc.nextInt();
        if (choice == 1) {
            System.out.print("Enter coupon code: ");
            String code = sc.next();
            System.out.print("Description: ");
            sc.nextLine();
            String desc = sc.nextLine();
            System.out.print("Is percentage? (1 for yes, 0 for fixed amount): ");
            int percent = sc.nextInt();
            System.out.print("Enter discount value: ");
            double val = sc.nextDouble();
            System.out.print("Enter minimum order value: ");
            double minVal = sc.nextDouble();
            coupons.add(new Coupon(code, desc, val, percent == 1, minVal));
            System.out.println("Coupon added.");
        } else if (choice == 2) {
            for (Coupon c : coupons) {
                System.out.printf("Code: %s - %s - Value: %.2f%s - Min Order: $%.2f - Active: %s\n",
                        c.code, c.description, c.discountValue, c.isPercentage ? "%" : "$",
                        c.minOrderValue, c.isActive ? "Yes" : "No");
            }
        } else if (choice == 3) {
            System.out.print("Enter coupon code to deactivate: ");
            String code = sc.next();
            for (Coupon c : coupons) {
                if (c.code.equals(code)) {
                    c.isActive = false;
                    System.out.println("Coupon deactivated.");
                    return;
                }
            }
            System.out.println("Not found.");
        }
    }

    @Override
    void showMenu() {
        System.out.println("\n--- Admin Panel ---");
        System.out.println("1. Add Restaurant");
        System.out.println("2. Add Menu Item to Restaurant");
        System.out.println("3. View All Orders");
        System.out.println("4. Update Order Status");
        System.out.println("5. Manage Coupons");
        System.out.println("6. Logout");
    }
}

// ------------------------- Main Application -------------------------
public class OnlineFoodOrderingSystem {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // Data
        List<Restaurant> restaurants = new ArrayList<>();
        int[] nextRestId = {1};
        Restaurant r1 = new Restaurant(nextRestId[0]++, "Pizza Planet", "Italian", 4.5);
        r1.addMenuItem(new MenuItem(101, "Margherita Pizza", 12.99, "Pizza"));
        r1.addMenuItem(new MenuItem(102, "Pepperoni Pizza", 14.99, "Pizza"));
        restaurants.add(r1);

        Restaurant r2 = new Restaurant(nextRestId[0]++, "Sushi World", "Japanese", 4.7);
        r2.addMenuItem(new MenuItem(201, "California Roll", 8.99, "Sushi"));
        r2.addMenuItem(new MenuItem(202, "Salmon Nigiri", 5.99, "Sushi"));
        restaurants.add(r2);

        List<Coupon> coupons = new ArrayList<>();
        coupons.add(new Coupon("SAVE10", "10% off on orders over $20", 10, true, 20.0));
        coupons.add(new Coupon("FLAT5", "$5 off no minimum", 5, false, 0.0));

        List<Order> allOrders = new ArrayList<>();
        int[] nextOrderId = {1000};

        // Users
        List<User> users = new ArrayList<>();
        users.add(new Customer(1, "Alice", "alice@example.com"));
        users.add(new Admin(2, "Admin", "admin@foodapp.com"));

        System.out.println("=== Welcome to Online Food Ordering System ===");
        System.out.println("1. Customer Login");
        System.out.println("2. Admin Login");
        System.out.print("Choice: ");
        int userType = sc.nextInt();

        if (userType == 1) {
            Customer cust = (Customer) users.get(0);
            int choice;
            do {
                cust.showMenu();
                System.out.print("Enter choice: ");
                choice = sc.nextInt();
                switch (choice) {
                    case 1: cust.placeOrder(restaurants, allOrders, coupons, nextOrderId, sc); break;
                    case 2: cust.trackMyOrders(); break;
                    case 3: System.out.println("Logging out. Goodbye!"); break;
                    default: System.out.println("Invalid choice.");
                }
            } while (choice != 3);
        } else if (userType == 2) {
            Admin admin = (Admin) users.get(1);
            int choice;
            do {
                admin.showMenu();
                System.out.print("Enter choice: ");
                choice = sc.nextInt();
                switch (choice) {
                    case 1: admin.addRestaurant(restaurants, nextRestId, sc); break;
                    case 2: admin.addMenuItem(restaurants, sc); break;
                    case 3: admin.viewAllOrders(allOrders); break;
                    case 4: admin.updateOrderStatus(allOrders, sc); break;
                    case 5: admin.manageCoupons(coupons, sc); break;
                    case 6: System.out.println("Admin logged out."); break;
                    default: System.out.println("Invalid choice.");
                }
            } while (choice != 6);
        } else {
            System.out.println("Invalid login type.");
        }
        sc.close();
    }
}