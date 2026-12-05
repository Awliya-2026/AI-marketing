# Backend Entity Reference for UML Class Diagram

This reference was extracted from the Java source under
`src/main/java/com/hackathon/bookingsystem/entity/`. Declarations, fields,
constructors, and methods below are based on the source as inspected.

## Conventions and interpretation

- All fields shown are declared `private` in the Java source. Methods and
  constructors are `public`, except where marked `protected` or `abstract`.
- None of the 20 entity class declarations includes an `implements` clause.
- Constructors are listed separately from methods.
- Only methods declared in each class are listed; inherited methods and
  `Object` methods are not repeated.
- JPA annotations describe persistence mappings. In particular,
  `@ManyToOne` and `@OneToMany` confirm associations, not UML composition.
- No association below can be confidently classified as aggregation or
  composition from the source alone. `CascadeType.ALL` is a persistence
  cascade setting and does not, by itself, prove UML composition.
- For JPA many-to-one fields, each source entity refers to at most one target;
  multiple source entities may refer to the same target. The source does not
  declare inverse collections for most of these relationships.

## Entity classes

### User

Source: [User.java](src/main/java/com/hackathon/bookingsystem/entity/User.java)

**Declaration:** `public abstract class User`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `userId` | JPA ID, generated |
| private | `String` | `fullName` | non-null column |
| private | `String` | `email` | non-null, unique column |
| private | `String` | `passwordHash` | non-null column; `@JsonIgnore` |
| private | `String` | `phoneNumber` | |
| private | `String` | `accountStatus` | `"ACTIVE"` |
| private | `String` | `gender` | |
| private | `Integer` | `age` | |
| private | `String` | `cardNumber` | `@JsonIgnore` |

**Constructors**

- `public User()`
- `public User(String fullName, String email, String passwordHash)`

**Methods**

- `public abstract String getDashboardSummary()`
- `public boolean login(String email, String rawPassword)`
- `public void logout()`
- `public void updateProfile(String fullName, String phoneNumber)`
- `public Long getUserId()`
- `public String getFullName()` / `public void setFullName(String fullName)`
- `public String getEmail()` / `public void setEmail(String email)`
- `public String getPasswordHash()` / `public void setPasswordHash(String passwordHash)`
- `public String getPhoneNumber()` / `public void setPhoneNumber(String phoneNumber)`
- `public String getAccountStatus()` / `public void setAccountStatus(String accountStatus)`
- `public String getGender()` / `public void setGender(String gender)`
- `public Integer getAge()` / `public void setAge(Integer age)`
- `public String getCardNumber()` / `public void setCardNumber(String cardNumber)`

**Relationships:** Generalization to `Customer`, `BusinessOwner`, and
`StaffAccount` (subclasses). No entity-valued fields are declared in `User`.

### Customer

Source: [Customer.java](src/main/java/com/hackathon/bookingsystem/entity/Customer.java)

**Declaration:** `public class Customer extends User`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `boolean` | `marketingPreference` | `true` |

**Constructors**

- `public Customer()`
- `public Customer(String fullName, String email, String passwordHash)`

**Methods**

- `public String getDashboardSummary()`
- `public boolean isMarketingPreference()`
- `public void setMarketingPreference(boolean marketingPreference)`

**Relationships:** Inherits from `User`. Other entity associations to
`Customer` are declared in `Appointment`, `Favorite`, and `Voucher`; those
fields are documented in the relationship inventory below.

### BusinessOwner

Source: [BusinessOwner.java](src/main/java/com/hackathon/bookingsystem/entity/BusinessOwner.java)

**Declaration:** `public class BusinessOwner extends User`

**Attributes:** None declared.

**Constructors**

- `public BusinessOwner()`
- `public BusinessOwner(String fullName, String email, String passwordHash)`

**Methods**

- `public String getDashboardSummary()`

**Relationships:** Inherits from `User`. `Business.owner` associates
`Business` with a `BusinessOwner`; `BusinessOwner` declares no inverse
collection or other entity-valued field.

### StaffAccount

Source: [StaffAccount.java](src/main/java/com/hackathon/bookingsystem/entity/StaffAccount.java)

**Declaration:** `public class StaffAccount extends User`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Staff` | `staff` | `@ManyToOne`, join column `staff_id` |

**Constructors**

- `public StaffAccount()`
- `public StaffAccount(String fullName, String email, String passwordHash, Staff staff)`

**Methods**

- `public String getDashboardSummary()`
- `public String getRank()`
- `public Staff getStaff()`
- `public void setStaff(Staff staff)`

**Relationships:** Inherits from `User`; has a many-to-one association to
`Staff` through `StaffAccount.staff`.

### Staff

Source: [Staff.java](src/main/java/com/hackathon/bookingsystem/entity/Staff.java)

**Declaration:** `public class Staff`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `staffId` | JPA ID, generated |
| private | `String` | `staffName` | non-null column |
| private | `String` | `role` | |
| private | `String` | `status` | `"ACTIVE"` |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id` |

**Constructors**

- `public Staff()`
- `public Staff(String staffName, String role)`

**Methods**

- `public Long getStaffId()`
- `public String getStaffName()` / `public void setStaffName(String staffName)`
- `public String getRole()` / `public void setRole(String role)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public Business getBusiness()` / `public void setBusiness(Business business)`

**Relationships:** Many-to-one association to `Business` through
`Staff.business`. Other entities refer to `Staff` through
`StaffAccount.staff`, `Appointment.staff`, `Availability.staff`, and
`StaffLeave.staff`.

### Business

Source: [Business.java](src/main/java/com/hackathon/bookingsystem/entity/Business.java)

**Declaration:** `public class Business`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `businessId` | JPA ID, generated |
| private | `String` | `businessName` | non-null column |
| private | `String` | `description` | |
| private | `String` | `address` | |
| private | `String` | `contactNumber` | |
| private | `String` | `businessCategory` | |
| private | `String` | `status` | `"OPEN"` |
| private | `double` | `monthlySalesTarget` | |
| private | `String` | `aboutUs` | column length 500 |
| private | `String` | `operatingHours` | |
| private | `String` | `imageUrl` | column length 1000 |
| private | `BusinessOwner` | `owner` | `@ManyToOne`, join column `owner_id` |
| private | `List<Service>` | `services` | `@OneToMany(mappedBy = "business", cascade = CascadeType.ALL)`; initialized to `new ArrayList<>()`; `@JsonIgnore` |

**Constructors**

- `public Business()`
- `public Business(String businessName, String businessCategory)`

**Methods**

- `public void updateBusinessDetails(String name, String description, String address, String contactNumber)`
- `public Long getBusinessId()`
- `public String getBusinessName()` / `public void setBusinessName(String businessName)`
- `public String getDescription()` / `public void setDescription(String description)`
- `public String getAddress()` / `public void setAddress(String address)`
- `public String getContactNumber()` / `public void setContactNumber(String contactNumber)`
- `public String getBusinessCategory()` / `public void setBusinessCategory(String businessCategory)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public double getMonthlySalesTarget()` / `public void setMonthlySalesTarget(double monthlySalesTarget)`
- `public String getAboutUs()` / `public void setAboutUs(String aboutUs)`
- `public String getImageUrl()` / `public void setImageUrl(String imageUrl)`
- `public String getOperatingHours()` / `public void setOperatingHours(String operatingHours)`
- `public BusinessOwner getOwner()` / `public void setOwner(BusinessOwner owner)`
- `public List<Service> getServices()` / `public void setServices(List<Service> services)`

**Relationships:** Many-to-one association to `BusinessOwner` through
`Business.owner`; one-to-many association to `Service` through
`Business.services`. The service collection has `CascadeType.ALL`, but
composition is not established by that annotation alone.

### Service

Source: [Service.java](src/main/java/com/hackathon/bookingsystem/entity/Service.java)

**Declaration:** `public abstract class Service`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `serviceId` | JPA ID, generated |
| private | `String` | `serviceName` | non-null column |
| private | `String` | `description` | |
| private | `double` | `price` | non-null column |
| private | `String` | `status` | `"ACTIVE"` |
| private | `String` | `imageUrl` | column length 1000 |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id` |

**Constructors**

- `public Service()`
- `protected Service(String serviceName, String description, double price)`

**Methods**

- `public abstract double calculateCancellationFee(Appointment appointment)`
- `public abstract int getSlotDurationMinutes()`
- `public Long getServiceId()`
- `public String getServiceName()` / `public void setServiceName(String serviceName)`
- `public String getDescription()` / `public void setDescription(String description)`
- `public double getPrice()` / `public void setPrice(double price)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public String getImageUrl()` / `public void setImageUrl(String imageUrl)`
- `public Business getBusiness()` / `public void setBusiness(Business business)`

**Relationships:** Generalization to `DentalService`, `HotelService`, and
`SalonService`. Many-to-one association to `Business` through
`Service.business`. `Appointment` is also a method-parameter dependency
through `calculateCancellationFee(Appointment)`, not a field association
from `Service`.

### DentalService

Source: [DentalService.java](src/main/java/com/hackathon/bookingsystem/entity/DentalService.java)

**Declaration:** `public class DentalService extends Service`

**Attributes:** None declared.

**Constructors**

- `public DentalService()`
- `public DentalService(String serviceName, String description, double price)`

**Methods**

- `public double calculateCancellationFee(Appointment appointment)`
- `public int getSlotDurationMinutes()`

**Relationships:** Inherits from `Service`. Has a method-parameter
dependency on `Appointment` through `calculateCancellationFee`; no
`Appointment` field is declared.

### HotelService

Source: [HotelService.java](src/main/java/com/hackathon/bookingsystem/entity/HotelService.java)

**Declaration:** `public class HotelService extends Service`

**Attributes:** None declared.

**Constructors**

- `public HotelService()`
- `public HotelService(String serviceName, String description, double price)`

**Methods**

- `public double calculateCancellationFee(Appointment appointment)`
- `public int getSlotDurationMinutes()`

**Relationships:** Inherits from `Service`. Has a method-parameter
dependency on `Appointment` through `calculateCancellationFee`; no
`Appointment` field is declared.

### SalonService

Source: [SalonService.java](src/main/java/com/hackathon/bookingsystem/entity/SalonService.java)

**Declaration:** `public class SalonService extends Service`

**Attributes:** None declared.

**Constructors**

- `public SalonService()`
- `public SalonService(String serviceName, String description, double price)`

**Methods**

- `public double calculateCancellationFee(Appointment appointment)`
- `public int getSlotDurationMinutes()`

**Relationships:** Inherits from `Service`. Has a method-parameter
dependency on `Appointment` through `calculateCancellationFee`; no
`Appointment` field is declared.

### Appointment

Source: [Appointment.java](src/main/java/com/hackathon/bookingsystem/entity/Appointment.java)

**Declaration:** `public class Appointment`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `appointmentId` | JPA ID, generated |
| private | `LocalDateTime` | `bookingDateTime` | |
| private | `LocalDate` | `appointmentDate` | non-null column |
| private | `LocalTime` | `startTime` | non-null column |
| private | `LocalTime` | `endTime` | |
| private | `String` | `status` | |
| private | `Customer` | `customer` | `@ManyToOne`, join column `customer_id`, non-null |
| private | `Service` | `service` | `@ManyToOne`, join column `service_id`, non-null |
| private | `Staff` | `staff` | `@ManyToOne`, join column `staff_id`; nullable by default |

**Constructors**

- `public Appointment()`
- `public Appointment(Customer customer, Service service, LocalDate appointmentDate, LocalTime startTime)`

**Methods**

- `public boolean isMoreThan24HoursAway()`
- `public boolean isMoreThan48HoursAway()`
- `public void cancel()`
- `public void reschedule(LocalDate newDate, LocalTime newTime)`
- `public Long getAppointmentId()`
- `public LocalDateTime getBookingDateTime()`
- `public LocalDate getAppointmentDate()` / `public void setAppointmentDate(LocalDate appointmentDate)`
- `public LocalTime getStartTime()` / `public void setStartTime(LocalTime startTime)`
- `public LocalTime getEndTime()` / `public void setEndTime(LocalTime endTime)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public Customer getCustomer()` / `public void setCustomer(Customer customer)`
- `public Staff getStaff()` / `public void setStaff(Staff staff)`
- `public Service getService()` / `public void setService(Service service)`

**Relationships:** Many-to-one associations to `Customer`, `Service`, and
`Staff`, through fields `customer`, `service`, and `staff`, respectively.
The customer and service join columns are non-null; the staff join column
does not specify `nullable = false`.

### Availability

Source: [Availability.java](src/main/java/com/hackathon/bookingsystem/entity/Availability.java)

**Declaration:** `public class Availability`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `availabilityId` | JPA ID, generated |
| private | `LocalDate` | `date` | non-null column |
| private | `LocalTime` | `fromTime` | non-null column |
| private | `LocalTime` | `toTime` | non-null column |
| private | `boolean` | `available` | `true` |
| private | `Staff` | `staff` | `@ManyToOne`, join column `staff_id`, non-null |

**Constructors:** No constructor is declared; Java supplies an implicit
public no-argument constructor.

**Methods**

- `public Long getAvailabilityId()`
- `public LocalDate getDate()` / `public void setDate(LocalDate date)`
- `public LocalTime getFromTime()` / `public void setFromTime(LocalTime fromTime)`
- `public LocalTime getToTime()` / `public void setToTime(LocalTime toTime)`
- `public boolean isAvailable()` / `public void setAvailable(boolean available)`
- `public Staff getStaff()` / `public void setStaff(Staff staff)`

**Relationships:** Many-to-one association to `Staff` through
`Availability.staff`.

### ChatSession

Source: [ChatSession.java](src/main/java/com/hackathon/bookingsystem/entity/ChatSession.java)

**Declaration:** `public class ChatSession`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `chatId` | JPA ID, generated |
| private | `LocalDateTime` | `createdAt` | non-null column |
| private | `User` | `user` | `@ManyToOne`, join column `user_id`, non-null |

**Constructors**

- `public ChatSession()`
- `public ChatSession(User user)`

**Methods**

- `public Long getChatId()`
- `public LocalDateTime getCreatedAt()`
- `public User getUser()` / `public void setUser(User user)`

**Relationships:** Many-to-one association to `User` through
`ChatSession.user`.

### Favorite

Source: [Favorite.java](src/main/java/com/hackathon/bookingsystem/entity/Favorite.java)

**Declaration:** `public class Favorite`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `favoriteId` | JPA ID, generated |
| private | `Customer` | `customer` | `@ManyToOne`, join column `customer_id`, non-null |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id`, non-null |

**Constructors:** No constructor is declared; Java supplies an implicit
public no-argument constructor.

**Methods**

- `public Long getFavoriteId()`
- `public Customer getCustomer()` / `public void setCustomer(Customer customer)`
- `public Business getBusiness()` / `public void setBusiness(Business business)`

**Relationships:** Many-to-one associations to `Customer` and `Business`,
through `Favorite.customer` and `Favorite.business`.

### MarketingRecommendation

Source: [MarketingRecommendation.java](src/main/java/com/hackathon/bookingsystem/entity/MarketingRecommendation.java)

**Declaration:** `public class MarketingRecommendation`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `recommendationId` | JPA ID, generated |
| private | `String` | `recommendationType` | |
| private | `String` | `suggestedContent` | column length 1000 |
| private | `String` | `reason` | column length 500 |
| private | `String` | `status` | `"PENDING"` |
| private | `LocalDateTime` | `createdAt` | |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id`, non-null |

**Constructors**

- `public MarketingRecommendation()`

**Methods**

- `public Long getRecommendationId()`
- `public String getRecommendationType()` / `public void setRecommendationType(String recommendationType)`
- `public String getSuggestedContent()` / `public void setSuggestedContent(String suggestedContent)`
- `public String getReason()` / `public void setReason(String reason)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public LocalDateTime getCreatedAt()`
- `public Business getBusiness()` / `public void setBusiness(Business business)`

**Relationships:** Many-to-one association to `Business` through
`MarketingRecommendation.business`.

### Notification

Source: [Notification.java](src/main/java/com/hackathon/bookingsystem/entity/Notification.java)

**Declaration:** `public class Notification`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `notificationId` | JPA ID, generated |
| private | `String` | `title` | |
| private | `String` | `message` | column length 1000 |
| private | `String` | `type` | |
| private | `boolean` | `isRead` | `false` |
| private | `LocalDateTime` | `createdAt` | |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id`, non-null |

**Constructors**

- `public Notification()`
- `public Notification(Business business, String type, String title, String message)`

**Methods**

- `public Long getNotificationId()`
- `public String getTitle()` / `public void setTitle(String title)`
- `public String getMessage()` / `public void setMessage(String message)`
- `public String getType()` / `public void setType(String type)`
- `public boolean isRead()` / `public void setRead(boolean read)`
- `public LocalDateTime getCreatedAt()`
- `public Business getBusiness()`

**Relationships:** Many-to-one association to `Business` through
`Notification.business`. No setter for `business` is declared.

### Promotion

Source: [Promotion.java](src/main/java/com/hackathon/bookingsystem/entity/Promotion.java)

**Declaration:** `public class Promotion`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `promotionId` | JPA ID, generated |
| private | `String` | `title` | non-null column |
| private | `String` | `description` | column length 1000 |
| private | `double` | `discountValue` | |
| private | `LocalDate` | `startDate` | |
| private | `LocalDate` | `expiryDate` | |
| private | `String` | `status` | `"DRAFT"` |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id` |

**Constructors:** No constructor is declared; Java supplies an implicit
public no-argument constructor.

**Methods**

- `public Long getPromotionId()`
- `public String getTitle()` / `public void setTitle(String title)`
- `public String getDescription()` / `public void setDescription(String description)`
- `public double getDiscountValue()` / `public void setDiscountValue(double discountValue)`
- `public LocalDate getStartDate()` / `public void setStartDate(LocalDate startDate)`
- `public LocalDate getExpiryDate()` / `public void setExpiryDate(LocalDate expiryDate)`
- `public Business getBusiness()` / `public void setBusiness(Business business)`
- `public String getStatus()` / `public void setStatus(String status)`

**Relationships:** Many-to-one association to `Business` through
`Promotion.business`.

### StaffLeave

Source: [StaffLeave.java](src/main/java/com/hackathon/bookingsystem/entity/StaffLeave.java)

**Declaration:** `public class StaffLeave`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `leaveId` | JPA ID, generated |
| private | `Staff` | `staff` | `@ManyToOne`, join column `staff_id`, non-null |
| private | `LocalDate` | `date` | non-null column |
| private | `LocalDate` | `endDate` | |
| private | `String` | `reason` | column length 500 |
| private | `String` | `status` | `"PENDING"` |

**Constructors:** No constructor is declared; Java supplies an implicit
public no-argument constructor.

**Methods**

- `public Long getLeaveId()`
- `public Staff getStaff()` / `public void setStaff(Staff staff)`
- `public LocalDate getEndDate()` / `public void setEndDate(LocalDate endDate)`
- `public LocalDate getDate()` / `public void setDate(LocalDate date)`
- `public String getReason()` / `public void setReason(String reason)`
- `public String getStatus()` / `public void setStatus(String status)`

**Relationships:** Many-to-one association to `Staff` through
`StaffLeave.staff`.

### Voucher

Source: [Voucher.java](src/main/java/com/hackathon/bookingsystem/entity/Voucher.java)

**Declaration:** `public class Voucher`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `voucherId` | JPA ID, generated |
| private | `String` | `code` | unique column |
| private | `String` | `title` | |
| private | `String` | `description` | column length 500 |
| private | `double` | `discountValue` | |
| private | `LocalDate` | `expiryDate` | |
| private | `String` | `status` | `"CLAIMED"` |
| private | `LocalDate` | `redeemedAt` | |
| private | `Customer` | `customer` | `@ManyToOne`, join column `customer_id`, non-null |
| private | `Business` | `business` | `@ManyToOne`, join column `business_id` |

**Constructors:** No constructor is declared; Java supplies an implicit
public no-argument constructor.

**Methods**

- `public Long getVoucherId()`
- `public String getCode()` / `public void setCode(String code)`
- `public String getTitle()` / `public void setTitle(String title)`
- `public String getDescription()` / `public void setDescription(String description)`
- `public double getDiscountValue()` / `public void setDiscountValue(double discountValue)`
- `public LocalDate getExpiryDate()` / `public void setExpiryDate(LocalDate expiryDate)`
- `public String getStatus()` / `public void setStatus(String status)`
- `public LocalDate getRedeemedAt()` / `public void setRedeemedAt(LocalDate redeemedAt)`
- `public Customer getCustomer()` / `public void setCustomer(Customer customer)`
- `public Business getBusiness()` / `public void setBusiness(Business business)`

**Relationships:** Many-to-one associations to `Customer` and `Business`,
through `Voucher.customer` and `Voucher.business`.

### AgentAction

Source: [AgentAction.java](src/main/java/com/hackathon/bookingsystem/entity/AgentAction.java)

**Declaration:** `public class AgentAction`

**Attributes**

| Access | Type | Field | Initial value / note |
|---|---|---|---|
| private | `Long` | `actionId` | JPA ID, generated |
| private | `String` | `actionType` | non-null column |
| private | `String` | `parametersJson` | column length 2000 |
| private | `String` | `status` | |
| private | `LocalDateTime` | `executedAt` | |
| private | `ChatSession` | `chatSession` | `@ManyToOne`, join column `chat_id`, non-null |

**Constructors**

- `public AgentAction()`
- `public AgentAction(ChatSession chatSession, String actionType, String parametersJson)`

**Methods**

- `public void markExecuted()`
- `public void markFailed()`
- `public Long getActionId()`
- `public String getActionType()` / `public void setActionType(String actionType)`
- `public String getParametersJson()` / `public void setParametersJson(String parametersJson)`
- `public String getStatus()`
- `public LocalDateTime getExecutedAt()`
- `public ChatSession getChatSession()`

**Relationships:** Many-to-one association to `ChatSession` through
`AgentAction.chatSession`. No setter for `chatSession` is declared.

## Relationship inventory

The table lists relationships confirmed by entity fields and JPA annotations.
Multiplicity indicates the mapping in the source; it does not claim that a
reverse Java property exists.

| Source | Exact relationship field | Target | Source-side mapping | UML relationship kind | Notes |
|---|---|---|---|---|---|
| `Business` | `owner: BusinessOwner` | `BusinessOwner` | `@ManyToOne`, `owner_id` | Association | Join column does not set `nullable = false`. |
| `Business` | `services: List<Service>` | `Service` | `@OneToMany(mappedBy = "business", cascade = CascadeType.ALL)` | Association | Collection side; cascade does not prove composition. |
| `Service` | `business: Business` | `Business` | `@ManyToOne`, `business_id` | Association | `nullable` not set to false. |
| `Staff` | `business: Business` | `Business` | `@ManyToOne`, `business_id` | Association | `nullable` not set to false. |
| `StaffAccount` | `staff: Staff` | `Staff` | `@ManyToOne`, `staff_id` | Association | `nullable` not set to false. |
| `Appointment` | `customer: Customer` | `Customer` | `@ManyToOne`, `customer_id`, non-null | Association | Required by persistence mapping. |
| `Appointment` | `service: Service` | `Service` | `@ManyToOne`, `service_id`, non-null | Association | Required by persistence mapping. |
| `Appointment` | `staff: Staff` | `Staff` | `@ManyToOne`, `staff_id` | Association | Nullable by default. |
| `Availability` | `staff: Staff` | `Staff` | `@ManyToOne`, `staff_id`, non-null | Association | Required by persistence mapping. |
| `ChatSession` | `user: User` | `User` | `@ManyToOne`, `user_id`, non-null | Association | Required by persistence mapping. |
| `Favorite` | `customer: Customer` | `Customer` | `@ManyToOne`, `customer_id`, non-null | Association | Required by persistence mapping. |
| `Favorite` | `business: Business` | `Business` | `@ManyToOne`, `business_id`, non-null | Association | Required by persistence mapping. |
| `MarketingRecommendation` | `business: Business` | `Business` | `@ManyToOne`, `business_id`, non-null | Association | Required by persistence mapping. |
| `Notification` | `business: Business` | `Business` | `@ManyToOne`, `business_id`, non-null | Association | Required by persistence mapping. |
| `Promotion` | `business: Business` | `Business` | `@ManyToOne`, `business_id` | Association | `nullable` not set to false. |
| `StaffLeave` | `staff: Staff` | `Staff` | `@ManyToOne`, `staff_id`, non-null | Association | Required by persistence mapping. |
| `Voucher` | `customer: Customer` | `Customer` | `@ManyToOne`, `customer_id`, non-null | Association | Required by persistence mapping. |
| `Voucher` | `business: Business` | `Business` | `@ManyToOne`, `business_id` | Association | `nullable` not set to false. |
| `AgentAction` | `chatSession: ChatSession` | `ChatSession` | `@ManyToOne`, `chat_id`, non-null | Association | Required by persistence mapping. |

## Inheritance relationships

| Child | Parent | Java declaration | UML kind |
|---|---|---|---|
| `Customer` | `User` | `Customer extends User` | Generalization / inheritance |
| `BusinessOwner` | `User` | `BusinessOwner extends User` | Generalization / inheritance |
| `StaffAccount` | `User` | `StaffAccount extends User` | Generalization / inheritance |
| `DentalService` | `Service` | `DentalService extends Service` | Generalization / inheritance |
| `HotelService` | `Service` | `HotelService extends Service` | Generalization / inheritance |
| `SalonService` | `Service` | `SalonService extends Service` | Generalization / inheritance |

## Dependencies and source limitations

- `Service.calculateCancellationFee(Appointment)` and its overrides in
  `DentalService`, `HotelService`, and `SalonService` use `Appointment` as a
  parameter. This is a UML dependency, not an association field.
- **Aggregation or composition:** No entity relationship is confirmed as
  aggregation or composition by the available Java/JPA source. In
  particular, the `Business.services` cascade setting is not sufficient
  proof of composition.
- **Reverse navigation:** Apart from `Business.services`, the source does
  not declare inverse collection fields for the many-to-one mappings. Do
  not draw bidirectional navigability unless supported by another source.
- **Unconfirmed business rules:** The source does not establish whether an
  owner must have at least one business, whether every staff member must
  have a business, or whether a particular customer/business/staff record
  is deleted together with a referring record.
- The Java classes use `String` fields for values that look like categories
  or statuses (for example `status`, `businessCategory`, `role`, and
  `recommendationType`); the entity source does not declare enums for them.
