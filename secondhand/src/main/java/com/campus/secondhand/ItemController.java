package com.campus.secondhand;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

@Controller
public class ItemController {

    @Autowired
    private PlatformManager manager;

    // 1. 前台商品首頁
    @GetMapping({"/", "/items"})
    public String viewItems(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        List<Item> filteredItems = manager.searchItems(keyword);
        model.addAttribute("items", filteredItems);
        model.addAttribute("keyword", keyword); 
        return "item";
    }

    // 2. 登入頁面跳轉
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // 3. 處理登入請求
    @PostMapping("/login")
    public String doLogin(@RequestParam("userId") String userId, 
                          @RequestParam("password") String password, 
                          HttpSession session, Model model) {
        if (manager.verifyUser(userId, password)) {
            session.setAttribute("loginUser", userId); 
            return "redirect:/items"; 
        } else {
            model.addAttribute("error", "學號或密碼錯誤！(管理員請輸入 admin/admin)");
            return "login";
        }
    }

    // 4. 註冊頁面跳轉
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    // 5. 處理註冊請求
    @PostMapping("/register")
    public String doRegister(@RequestParam("userId") String userId, 
                             @RequestParam("password") String password, Model model) {
        if (manager.registerUser(userId, password)) {
            model.addAttribute("success", "註冊成功！請前往登入。");
        } else {
            model.addAttribute("error", "註冊失敗！該學號已被註冊或帳號不合法。");
        }
        return "register";
    }

    // 6. 登出
    @GetMapping("/logout")
    public String doLogout(HttpSession session) {
        session.invalidate(); 
        return "redirect:/items";
    }

    // 7. 上架商品頁面
    @GetMapping("/add")
    public String addPage(HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/login"; 
        }
        return "add";
    }

    @PostMapping("/add")
    public String doAddProduct(@RequestParam("title") String title, 
                               @RequestParam("price") int price,
                               @RequestParam("sellerId") String sellerId,
                               @RequestParam(value = "tags", required = false) String tags,
                               HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/login";
        }
        
        String uniqueItemId = "ITEM" + System.currentTimeMillis();
        
        // 建立新物件並塞入自動編號
        Item newItem = new Item(uniqueItemId, title, price, sellerId, "上架中", tags);
        manager.addItem(newItem);
        
        return "redirect:/items"; 
    }

    // 9. 管理員後台頁面
    @GetMapping("/admin")
    public String adminPage(HttpSession session, Model model) { 
        String currentUser = (String) session.getAttribute("loginUser");
        if (!"admin".equals(currentUser)) {
            return "redirect:/items"; 
        }
        List<Item> allItems = manager.loadFromFile();
        model.addAttribute("items", allItems); 
        return "admin";
    }

    // 10. 後台修改商品狀態
    @PostMapping("/admin/updateStatus")
    public String adminUpdateStatus(@RequestParam("itemId") String itemId,
                                    @RequestParam("newStatus") String newStatus,
                                    HttpSession session) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (!"admin".equals(currentUser)) {
            return "redirect:/items";
        }
        if (newStatus != null && !newStatus.isEmpty()) {
            manager.updateStatus(itemId, newStatus);
        }
        return "redirect:/admin"; 
    }

    // A. 跳轉到商品詳情頁
    @GetMapping("/items/detail/{itemId}")
    public String itemDetailPage(@PathVariable("itemId") String itemId, Model model) {
        Item item = manager.getItemById(itemId);
        model.addAttribute("item", item);
        return "detail";
    }

    // B. 處理買家下單購買表單
    @PostMapping("/buy")
    public String doBuyItem(@RequestParam("itemId") String itemId,
                            @RequestParam("meetupTime") String meetupTime,
                            @RequestParam("meetupPlace") String meetupPlace,
                            HttpSession session) {
        String buyerId = (String) session.getAttribute("loginUser");
        if (buyerId == null) return "redirect:/login";

        String orderId = "ORD" + System.currentTimeMillis();
        Order newOrder = new Order(orderId, itemId, buyerId, meetupTime, meetupPlace);
        manager.saveOrder(newOrder);
        manager.updateStatus(itemId, "已下單");

        return "redirect:/items"; 
    }

    // C. 賣家專屬商品管理分頁
    @GetMapping("/myshop")
    public String myShopPage(HttpSession session, Model model) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (currentUser == null) return "redirect:/login";

        List<Item> myItems = manager.getItemsBySeller(currentUser);
        model.addAttribute("items", myItems);
        return "myshop";
    }

    // D. 賣家查看該商品的買家面交資訊
    @GetMapping("/myshop/order/{itemId}")
    public String viewMeetupOrder(@PathVariable("itemId") String itemId, HttpSession session, Model model) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (currentUser == null) return "redirect:/login";

        Item item = manager.getItemById(itemId);
        if (item == null || !item.getSellerId().equals(currentUser)) {
            return "redirect:/myshop";
        }

        Order order = manager.getOrderByItemId(itemId);
        model.addAttribute("item", item);
        model.addAttribute("order", order);
        return "view_order";
    }

    // E. 處理點擊「加入最愛」
    @PostMapping("/favorites/add")
    public String addToFavorites(@RequestParam("itemId") String itemId, HttpSession session) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (currentUser == null) return "redirect:/login";
        manager.addFavorite(currentUser, itemId);
        return "redirect:/items/detail/" + itemId;
    }

    // F. 處理點擊「取消最愛」
    @PostMapping("/favorites/remove")
    public String removeFromFavorites(@RequestParam("itemId") String itemId, 
                                      @RequestParam(value = "redirectPage", defaultValue = "detail") String redirectPage,
                                      HttpSession session) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (currentUser == null) return "redirect:/login";
        manager.removeFavorite(currentUser, itemId);
        if ("myfav".equals(redirectPage)) {
            return "redirect:/favorites";
        }
        return "redirect:/items/detail/" + itemId; 
    }

    // G. 我的最愛商品清單分頁
    @GetMapping("/favorites")
    public String myFavoritesPage(HttpSession session, Model model) {
        String currentUser = (String) session.getAttribute("loginUser");
        if (currentUser == null) return "redirect:/login";
        List<Item> favItems = manager.getUserFavorites(currentUser);
        model.addAttribute("items", favItems);
        return "myfavorites";
    }
}