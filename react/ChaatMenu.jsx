import React, { useState } from 'react';

// Data-driven list of delectable Indian hotel bistro items
const MENU_ITEMS = [
  {
    id: "special_jalebi_rabri",
    name: "Kesar Mango Rabri Jalebi",
    description: "Chef's signature sweet masterpiece: live-fried thin saffron Jalebi spirals tiered with rich creamy Mango Rabri, pistachios and edible gold leaf.",
    price: 180,
    category: "Indian Sweets",
    rating: 5.0,
    tag: "Signature Special",
    emoji: "👑"
  },
  {
    id: "golgappa",
    name: "Crispy Golgappa (Pani Puri)",
    description: "8 Crispy wheat bubbles filled with spiced potato-mash and drowned in ice-cold herbal mint and sour-sweet tamarind waters.",
    price: 90,
    category: "Chaat",
    rating: 4.9,
    tag: "Spicy",
    emoji: "🥣"
  },
  {
    id: "tikkichaat",
    name: "Karari Tikki Chaat",
    description: "Double gold-fried crispy potato tikkis pressed and lathered with whipped sweet yogurt, fresh mint-chili spread, sour red sauce, and crunchy sev.",
    price: 120,
    category: "Chaat",
    rating: 4.8,
    tag: "Popular",
    emoji: "🥔"
  },
  {
    id: "chowmein",
    name: "Stall-Style Chowmein",
    description: "Wok-fried high heat noodles tossed in sesame oil with shredded crisp cabbage, spring onion, carrots, premium soy, and desi-Chinese chili paste.",
    price: 140,
    category: "Noodles",
    rating: 4.7,
    tag: "Hot & Spicy",
    emoji: "🍜"
  },
  {
    id: "jalebi",
    name: "Kesar Desi Ghee Jalebi",
    description: "Live fried paper-thin crispy web spirals soaked in pure kesar (saffron) sugary nectar. Served screamingly hot.",
    price: 100,
    category: "Indian Sweets",
    rating: 4.9,
    tag: "Live",
    emoji: "🌀"
  },
  {
    id: "laddoo",
    name: "Shahi Motichoor Laddoo",
    description: "Mouth-melting fine boondi laddoos saturated with pure country ghee, green cardamom spice, and slivered pistachios.",
    price: 80,
    category: "Indian Sweets",
    rating: 4.6,
    tag: "Premium",
    emoji: "🟡"
  },
  {
    id: "rasgulla",
    name: "Spongy Chhena Rasgulla",
    description: "Delicate soft paneer spheres boiled until cloudy and soaked in refreshing rose-sugarcane cardamon light syrup.",
    price: 70,
    category: "Indian Sweets",
    rating: 4.8,
    tag: "Chilled",
    emoji: "⚪"
  }
];

const CATEGORIES = ["All Items", "Chaat", "Noodles", "Indian Sweets"];

export default function ChaatMenu() {
  const [activeCategory, setActiveCategory] = useState("All Items");
  const [searchQuery, setSearchQuery] = useState("");
  const [cart, setCart] = useState({});
  const [isCartOpen, setIsCartOpen] = useState(false);
  const [isOrderCompleted, setIsOrderCompleted] = useState(false);
  const [placedOrder, setPlacedOrder] = useState(null);

  // Recent Orders persistence state
  const [recentOrders, setRecentOrders] = useState([]);
  const [loyaltyPoints, setLoyaltyPoints] = useState(0);

  // Load from localStorage on mount
  React.useEffect(() => {
    try {
      const saved = localStorage.getItem("recent_orders");
      if (saved) {
        setRecentOrders(JSON.parse(saved));
      }
      const savedPoints = localStorage.getItem("loyalty_points");
      if (savedPoints) {
        setLoyaltyPoints(parseInt(savedPoints, 10) || 0);
      }
    } catch (err) {
      console.error("Failed to load recent orders or loyalty points", err);
    }
  }, []);

  // Countdown timer states
  const [timeLeft, setTimeLeft] = useState(0);
  const [speedMultiplier, setSpeedMultiplier] = useState(1);
  const [estimatedDuration, setEstimatedDuration] = useState(120);

  // Checkout info states
  const [guestName, setGuestName] = useState("");
  const [deliveryMode, setDeliveryMode] = useState("Room"); // Room / Table
  const [roomNumber, setRoomNumber] = useState("");
  const [tableNumber, setTableNumber] = useState("");

  // React timer tick
  React.useEffect(() => {
    if (isOrderCompleted && timeLeft > 0) {
      const interval = setInterval(() => {
        setTimeLeft(prev => {
          if (prev <= 1) {
            clearInterval(interval);
            return 0;
          }
          return prev - 1;
        });
      }, 1000 / speedMultiplier);

      return () => clearInterval(interval);
    }
  }, [isOrderCompleted, timeLeft, speedMultiplier]);

  const progressVal = estimatedDuration > 0 ? (estimatedDuration - timeLeft) / estimatedDuration : 0;

  const getStatusText = () => {
    if (timeLeft === 0) return "🚀 Out for Delivery! Waiter Rohit in route • Hot & Fresh!";
    if (progressVal <= 0.15) return "👨‍🍳 Chef Rohit checked ingredients: Spiced dough ready!";
    if (progressVal <= 0.35) return "🔥 Frying fresh hot tikkis & fluffing Golgappas under counters lights...";
    if (progressVal <= 0.55) return "🍲 Toss-wok noodles in garlic oil, adding green chilies...";
    if (progressVal <= 0.70) return "🍯 Glazing cardamoms & saffron syrups on golden Jalebi web...";
    return "📦 Packing delicacies in hot insulated eco-boxes...";
  };

  // Filter items based on category and search query
  const filteredItems = MENU_ITEMS.filter(item => {
    const matchesCategory = activeCategory === "All Items" || item.category === activeCategory;
    const matchesSearch = item.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
                          item.description.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesCategory && matchesSearch;
  });

  const addToCart = (id) => {
    setCart(prev => ({ ...prev, [id]: (prev[id] || 0) + 1 }));
  };

  const removeFromCart = (id) => {
    setCart(prev => {
      const updated = { ...prev };
      if (!updated[id]) return prev;
      if (updated[id] <= 1) {
        delete updated[id];
      } else {
        updated[id] -= 1;
      }
      return updated;
    });
  };

  const clearCart = () => {
    setCart({});
  };

  const deleteItemEntirely = (id) => {
    setCart(prev => {
      const updated = { ...prev };
      delete updated[id];
      return updated;
    });
  };

  const totalCartCount = Object.values(cart).reduce((a, b) => a + b, 0);
  const totalPrice = MENU_ITEMS.reduce((sum, item) => sum + (cart[item.id] || 0) * item.price, 0);

  const handleCheckoutSubmit = (e) => {
    e.preventDefault();
    if (!guestName.trim()) return;
    if (deliveryMode === "Room" && !roomNumber.trim()) return;
    if (deliveryMode === "Table" && !tableNumber.trim()) return;

    const orderedItemsList = Object.keys(cart).map(id => {
      const item = MENU_ITEMS.find(m => m.id === id);
      return {
        name: item.name,
        qty: cart[id],
        price: item.price,
        emoji: item.emoji,
        total: cart[id] * item.price
      };
    });

    const totalQty = orderedItemsList.reduce((sum, item) => sum + item.qty, 0);
    // Allocate 45 seconds per item qty, clamped between 90 and 240 seconds
    const duration = Math.min(Math.max(totalQty * 45, 90), 240);

    const mockOrderId = `#ZB-${Math.floor(1000 + Math.random() * 9000)}`;
    const destination = deliveryMode === "Room" ? `Room ${roomNumber}` : `Table ${tableNumber}`;

    const completedOrder = {
      orderId: mockOrderId,
      guestName: guestName,
      deliveryMode: deliveryMode,
      targetLocation: destination,
      items: orderedItemsList,
      totalBill: totalPrice,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };

    setPlacedOrder(completedOrder);

    // Calculate points earned (1 point per every ₹10 spent)
    const pointsEarned = Math.floor(totalPrice / 10);
    setLoyaltyPoints(prev => {
      const updatedPoints = prev + pointsEarned;
      try {
        localStorage.setItem("loyalty_points", updatedPoints);
      } catch (err) {
        console.error("Failed to save loyalty points", err);
      }
      return updatedPoints;
    });

    // Update and store recent orders (up to 3) in local storage
    setRecentOrders(prev => {
      const updated = [completedOrder, ...prev].slice(0, 3);
      try {
        localStorage.setItem("recent_orders", JSON.stringify(updated));
      } catch (err) {
        console.error("Failed to save recent orders", err);
      }
      return updated;
    });

    setEstimatedDuration(duration);
    setTimeLeft(duration);
    setSpeedMultiplier(1);
    setCart({});
    setIsCartOpen(false);
    setIsOrderCompleted(true);
  };

  const handleQuickReorder = (pastOrder) => {
    const reloadedCart = {};
    pastOrder.items.forEach(orderItem => {
      const match = MENU_ITEMS.find(m => m.name === orderItem.name);
      if (match) {
        reloadedCart[match.id] = orderItem.qty;
      }
    });
    setCart(reloadedCart);
    setIsCartOpen(true);
  };

  const resetOrderFlow = () => {
    setPlacedOrder(null);
    setIsOrderCompleted(false);
    setGuestName("");
    setRoomNumber("");
    setTableNumber("");
    setTimeLeft(0);
  };

  return (
    <div className="min-h-screen bg-amber-50/40 text-stone-800 font-sans p-4 md:p-8 relative overflow-x-hidden">
      <div className="max-w-4xl mx-auto bg-white rounded-3xl shadow-xl overflow-hidden border border-amber-150">
        
        {/* Colorful Aesthetic Header */}
        <div className="relative bg-gradient-to-r from-orange-600 via-amber-500 to-emerald-600 text-white p-6 md:p-10 text-center">
          <div className="absolute inset-0 bg-black/10 mix-blend-overlay"></div>
          <span className="text-xs uppercase tracking-widest font-bold text-amber-200 bg-black/25 px-3 py-1 rounded-full">
            Lobby Counter • Grand Plaza Hotel
          </span>
          <h1 className="text-3xl md:text-5xl font-black tracking-tight mt-3 mb-2">
            ZAYKA HOTEL BISTRO
          </h1>
          <p className="text-amber-100 text-sm md:text-base max-w-lg mx-auto font-medium">
            Savor hot chaats, wok noodles, and live-fried Indian sweets prepared in pure desi ghee.
          </p>
        </div>

        {/* Golden Loyalty Member Club Banner */}
        <div className="bg-amber-500/10 border-b border-amber-500/20 px-6 py-4 flex flex-col sm:flex-row items-center justify-between gap-3 text-center sm:text-left">
          <div className="flex flex-col sm:flex-row items-center gap-3">
            <span className="text-2xl">🏆</span>
            <div>
              <p className="text-xs font-black text-amber-800 uppercase tracking-wider">Zayka Club Loyalty Member</p>
              <p className="text-[11px] text-stone-500 font-medium">Earn 1 Point for every ₹10 spent. Redeem for free live delicacies!</p>
            </div>
          </div>
          <div className="bg-gradient-to-r from-amber-500 to-yellow-500 px-4 py-2 rounded-2xl flex items-center gap-1.5 shadow-sm border border-amber-400 shrink-0">
            <span className="text-stone-900 text-xs font-bold tracking-tight">🌟 {loyaltyPoints} POINTS</span>
          </div>
        </div>

        {/* Filter & Search Bar Workspace */}
        <div className="p-6 border-b border-stone-100 bg-stone-50/50">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
            
            {/* Horizontal Scroll Categories */}
            <div className="flex gap-2 overflow-x-auto pb-1 scrollbar-none">
              {CATEGORIES.map(category => (
                <button
                  key={category}
                  onClick={() => setActiveCategory(category)}
                  className={`px-4 py-2 rounded-2xl text-xs font-bold whitespace-nowrap transition-all duration-200 ${
                    activeCategory === category
                      ? "bg-orange-600 text-white shadow-md shadow-orange-600/10"
                      : "bg-white text-stone-600 hover:bg-stone-100 border border-stone-200/60"
                  }`}
                >
                  {category}
                </button>
              ))}
            </div>

            {/* Flat Search Field */}
            <div className="relative">
              <input
                type="text"
                placeholder="Search golgappa, sweets..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full md:w-64 px-4 py-2 pl-9 text-sm bg-white border border-stone-200 rounded-2xl focus:outline-none focus:ring-2 focus:ring-orange-500 focus:border-transparent transition-all duration-150"
              />
              <span className="absolute left-3 top-2.5 text-stone-400 text-xs">🔍</span>
            </div>
          </div>
        </div>

        {/* Recent Orders Horizontal Scroll Ribbon */}
        {!searchQuery && recentOrders.length > 0 && (
          <div className="px-6 py-4 bg-amber-50/15 border-b border-amber-900/5">
            <div className="flex items-center justify-between mb-2.5">
              <h3 className="text-xs font-black text-amber-800 tracking-wider uppercase flex items-center gap-1.5">
                <span>🕒</span> Your Recent Orders
              </h3>
              <span className="text-[10px] text-stone-400 font-bold">Swipe & Tap to Reorder</span>
            </div>
            <div className="flex gap-3 overflow-x-auto pb-2 scrollbar-none">
              {recentOrders.map((order, rIdx) => (
                <div
                  key={rIdx}
                  onClick={() => handleQuickReorder(order)}
                  className="flex-shrink-0 w-52 bg-white p-3 rounded-2xl border border-stone-150 hover:border-orange-500 cursor-pointer transition shadow-xs flex flex-col justify-between group"
                >
                  <div className="flex justify-between items-center mb-1">
                    <span className="text-[10px] font-black text-orange-600 font-mono">{order.orderId}</span>
                    <span className="text-xs font-black text-stone-800">₹{order.totalBill}</span>
                  </div>
                  <p className="text-[10px] text-stone-500 line-clamp-1 mb-2 group-hover:text-stone-700 transition">
                    {order.items.map(it => `${it.qty}x ${it.name}`).join(", ")}
                  </p>
                  <div className="w-full bg-orange-50 text-[9px] font-black text-orange-600 text-center py-1.5 rounded-xl group-hover:bg-orange-650 group-hover:text-white transition-all">
                    ⚡ TAP TO REORDER
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Dynamic Data-driven Menu Rows */}
        <div className="p-6 space-y-4">
          {filteredItems.length === 0 ? (
            <div className="text-center py-12 text-stone-400">
              <span className="text-4xl block mb-2">🍽️</span>
              <p className="font-semibold text-stone-600">No items match your choice</p>
              <p className="text-xs">Try selecting another filter or adjusting your search.</p>
            </div>
          ) : (
            filteredItems.map(item => {
              const qty = cart[item.id] || 0;
              return (
                <div 
                  key={item.id} 
                  className={`flex flex-col sm:flex-row sm:items-center justify-between p-4 rounded-2xl border transition-all duration-200 bg-white ${
                    item.id === "special_jalebi_rabri"
                      ? "border-amber-400 bg-amber-50/20 shadow-md shadow-amber-500/5"
                      : "border-stone-150 hover:border-amber-200"
                  }`}
                >
                  {/* Left Side: Detail Body */}
                  <div className="flex gap-4 items-start">
                    <span className="text-4xl p-3 rounded-2xl bg-amber-50 text-center select-none" role="img" aria-label={item.name}>
                      {item.emoji}
                    </span>
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="font-bold text-stone-900 text-base md:text-lg">{item.name}</h3>
                        <span className={`px-2 py-0.5 rounded text-[10px] font-extrabold uppercase tracking-wider ${
                          item.id === 'special_jalebi_rabri'
                            ? "bg-amber-100 text-amber-700 font-black border border-amber-300"
                            : "bg-orange-50 text-orange-600"
                        }`}>
                          {item.tag}
                        </span>
                      </div>
                      <p className="text-stone-500 text-xs md:text-sm mt-1 leading-relaxed max-w-xl">
                        {item.description}
                      </p>
                      
                      {/* Price Tag & Rating Row */}
                      <div className="flex items-center gap-4 mt-2">
                        <span className="text-orange-600 font-extrabold text-lg">₹{item.price}</span>
                        <div className="flex items-center text-xs text-amber-500 font-bold gap-1">
                          <span>★</span>
                          <span>{item.rating.toFixed(1)}</span>
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Right Side: Quantity Stepper Column */}
                  <div className="mt-4 sm:mt-0 flex sm:flex-col items-center justify-end gap-2">
                    {qty > 0 ? (
                      <div className="flex items-center bg-stone-100 rounded-xl overflow-hidden border border-stone-200">
                        <button 
                          onClick={() => removeFromCart(item.id)}
                          className="px-3 py-1.5 hover:bg-stone-200 text-stone-600 font-bold text-sm transition-colors"
                        >
                          -
                        </button>
                        <span className="px-3 text-stone-800 font-black text-sm">{qty}</span>
                        <button 
                          onClick={() => addToCart(item.id)}
                          className="px-3 py-1.5 hover:bg-stone-200 text-stone-600 font-bold text-sm transition-colors"
                        >
                          +
                        </button>
                      </div>
                    ) : (
                      <button
                        onClick={() => addToCart(item.id)}
                        className="w-full sm:w-28 px-4 py-2 bg-orange-600 hover:bg-orange-700 text-white text-xs font-black rounded-xl shadow-md shadow-orange-500/10 hover:shadow-lg transition-all duration-150"
                      >
                        ADD
                      </button>
                    )}
                  </div>
                </div>
              );
            })
          )}
        </div>

        {/* Persistent Basket Summary Bar */}
        {totalCartCount > 0 && (
          <div className="bg-stone-900 text-white p-5 px-6 flex items-center justify-between rounded-t-3xl shadow-2xl">
            <div>
              <p className="text-stone-400 text-xs font-bold uppercase tracking-wider">{totalCartCount} items selected</p>
              <div className="flex items-baseline gap-2">
                <p className="text-2xl font-black text-amber-400">₹{totalPrice}</p>
                <button 
                  onClick={clearCart} 
                  className="text-[10px] text-stone-400 hover:text-red-400 underline font-medium tracking-wider"
                >
                  Clear All
                </button>
              </div>
            </div>
            <button 
              onClick={() => setIsCartOpen(true)}
              className="px-6 py-3 bg-gradient-to-r from-emerald-500 to-green-600 hover:from-emerald-600 hover:to-green-700 text-white text-sm font-black rounded-2xl shadow-lg transition-all duration-150 active:scale-95 flex items-center gap-2"
            >
              <span>🛒 View Basket & Pay</span>
              <span className="bg-white/20 text-white rounded-full text-xs w-5 h-5 flex items-center justify-center font-black">
                {totalCartCount}
              </span>
            </button>
          </div>
        )}

      </div>

      {/* Slide-over Side Cart Drawer / Modal Summary Container */}
      {isCartOpen && (
        <div className="fixed inset-0 z-50 bg-black/60 shadow-2xl backdrop-blur-xs flex justify-end transition-opacity duration-300">
          <div className="w-full max-w-md bg-stone-50 h-full flex flex-col shadow-2xl relative border-l border-amber-900/10">
            
            {/* Cart Drawer Header */}
            <div className="p-5 bg-gradient-to-r from-orange-600 to-amber-500 text-white flex items-center justify-between">
              <div>
                <h2 className="text-lg font-black tracking-tight">Your Delicacy Basket</h2>
                <p className="text-amber-100 text-xs">{totalCartCount} Fresh Street Specialties selected</p>
              </div>
              <button 
                onClick={() => setIsCartOpen(false)}
                className="w-8 h-8 rounded-full bg-black/15 flex items-center justify-center hover:bg-black/35 transition-colors focus:outline-none"
              >
                <span className="text-lg font-bold">✕</span>
              </button>
            </div>

            {/* Cart Body - List of Items */}
            <div className="flex-1 overflow-y-auto p-5 space-y-4">
              {totalCartCount === 0 ? (
                <div className="h-full flex flex-col justify-between py-4">
                  <div className="flex flex-col items-center justify-center text-center text-stone-400 my-auto">
                    <span className="text-5xl block mb-3">🧺</span>
                    <p className="font-bold text-stone-600 text-base">Your Basket is Empty</p>
                    <p className="text-xs px-8 mt-1">Select crispy items on the counter and configure them with authentic spicy toppings!</p>
                    <button 
                      onClick={() => setIsCartOpen(false)}
                      className="mt-6 px-5 py-2 bg-stone-200 hover:bg-stone-300 text-stone-800 text-xs font-black rounded-xl transition"
                    >
                      Browse Fast Food Menu
                    </button>
                  </div>

                  {recentOrders.length > 0 && (
                    <div className="mt-8 border-t border-stone-200 pt-6">
                      <h3 className="text-xs font-black text-stone-600 tracking-wider uppercase mb-3 text-left">🕒 Quick Reorder Past Specials</h3>
                      <div className="space-y-3">
                        {recentOrders.map((order, oIdx) => (
                          <div 
                            key={oIdx} 
                            onClick={() => handleQuickReorder(order)}
                            className="bg-white p-3 rounded-2xl border border-stone-200 hover:border-orange-500 cursor-pointer transition text-left shadow-xs flex flex-col gap-1.5 group"
                          >
                            <div className="flex justify-between items-center">
                              <span className="text-[11px] font-black text-orange-600">{order.orderId}</span>
                              <span className="text-xs font-black text-stone-800">₹{order.totalBill}</span>
                            </div>
                            <p className="text-[11px] text-stone-500 line-clamp-1 group-hover:text-stone-700 transition">
                              {order.items.map(it => `${it.qty}x ${it.name}`).join(", ")}
                            </p>
                            <div className="text-[10px] text-orange-500 font-bold flex items-center gap-1 mt-0.5">
                              <span>⚡ One-Tap Reorder</span>
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              ) : (
                <>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-black text-stone-400 tracking-wider uppercase">Itemized Selection</span>
                    <button 
                      onClick={clearCart}
                      className="text-xs text-red-500 hover:text-red-700 font-bold underline focus:outline-none"
                    >
                      Empty Basket
                    </button>
                  </div>

                  <div className="space-y-3">
                    {Object.keys(cart).map(id => {
                      const item = MENU_ITEMS.find(m => m.id === id);
                      if (!item) return null;
                      const qty = cart[id];
                      return (
                        <div key={id} className="bg-white p-3.5 rounded-2xl border border-stone-200/60 shadow-xs flex items-center justify-between">
                          <div className="flex items-center gap-3">
                            <span className="text-2xl p-1 bg-stone-50 rounded-lg">{item.emoji}</span>
                            <div>
                              <h4 className="font-bold text-stone-800 text-sm">{item.name}</h4>
                              <p className="text-xs text-orange-600 font-black mt-0.5">
                                ₹{item.price} <span className="text-stone-400 font-normal">each</span>
                              </p>
                            </div>
                          </div>

                          <div className="flex items-center gap-3">
                            {/* Quantity buttons inside order summary */}
                            <div className="flex items-center bg-stone-100 rounded-lg overflow-hidden border border-stone-200">
                              <button 
                                onClick={() => removeFromCart(id)}
                                className="px-2 py-1 text-xs hover:bg-stone-200 text-stone-600 font-bold"
                              >
                                -
                              </button>
                              <span className="px-2.5 text-stone-800 font-black text-xs">{qty}</span>
                              <button 
                                onClick={() => addToCart(id)}
                                className="px-2 py-1 text-xs hover:bg-stone-200 text-stone-600 font-bold"
                              >
                                +
                              </button>
                            </div>

                            {/* Item total price & delete button */}
                            <div className="text-right min-w-[50px]">
                              <p className="text-xs text-stone-800 font-extrabold">₹{item.price * qty}</p>
                              <button 
                                onClick={() => deleteItemEntirely(id)}
                                className="text-[10px] text-stone-400 hover:text-red-500 focus:outline-none"
                              >
                                Delete
                              </button>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  {/* Checkout Form Section */}
                  <div className="pt-4 border-t border-stone-200 mt-6">
                    <span className="text-xs font-black text-stone-400 tracking-wider uppercase block mb-3">Lobby Dispatch Preferences</span>
                    
                    <form onSubmit={handleCheckoutSubmit} className="space-y-4">
                      {/* Delivery Mode Toggle */}
                      <div>
                        <label className="text-xs font-bold text-stone-600 block mb-1.5">Where should we dispatch?</label>
                        <div className="grid grid-cols-2 gap-3">
                          <button
                            type="button"
                            onClick={() => setDeliveryMode("Room")}
                            className={`py-2 px-3 rounded-xl text-xs font-bold transition-all border flex items-center justify-center gap-2 ${
                              deliveryMode === "Room"
                                ? "bg-amber-100 border-amber-300 text-amber-800"
                                : "bg-white border-stone-200 text-stone-600 hover:bg-stone-100"
                            }`}
                          >
                            <span>🚪 Room Service</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => setDeliveryMode("Table")}
                            className={`py-2 px-3 rounded-xl text-xs font-bold transition-all border flex items-center justify-center gap-2 ${
                              deliveryMode === "Table"
                                ? "bg-amber-100 border-amber-300 text-amber-800"
                                : "bg-white border-stone-200 text-stone-600 hover:bg-stone-100"
                            }`}
                          >
                            <span>🛋️ Lobby Table</span>
                          </button>
                        </div>
                      </div>

                      {/* Guest name */}
                      <div>
                        <label className="text-xs font-bold text-stone-600 block mb-1">Registered Guest Name</label>
                        <input
                          type="text"
                          required
                          value={guestName}
                          onChange={(e) => setGuestName(e.target.value)}
                          placeholder="e.g. Mr. Sharma / Ms. Kapoor"
                          className="w-full text-sm px-3.5 py-2.5 bg-white border border-stone-250 rounded-xl focus:outline-none focus:ring-2 focus:ring-orange-500 transition-all"
                        />
                      </div>

                      {/* Location details */}
                      {deliveryMode === "Room" ? (
                        <div>
                          <label className="text-xs font-bold text-stone-600 block mb-1">Hotel Room Number</label>
                          <input
                            type="text"
                            required
                            value={roomNumber}
                            onChange={(e) => setRoomNumber(e.target.value)}
                            placeholder="e.g. 306 or 410"
                            className="w-full text-sm px-3.5 py-2.5 bg-white border border-stone-250 rounded-xl focus:outline-none focus:ring-2 focus:ring-orange-500 transition-all"
                          />
                        </div>
                      ) : (
                        <div>
                          <label className="text-xs font-bold text-stone-600 block mb-1">Lobby Lounge Table Number</label>
                          <input
                            type="text"
                            required
                            value={tableNumber}
                            onChange={(e) => setTableNumber(e.target.value)}
                            placeholder="e.g. Table 4 or Table 12"
                            className="w-full text-sm px-3.5 py-2.5 bg-white border border-stone-250 rounded-xl focus:outline-none focus:ring-2 focus:ring-orange-500 transition-all"
                          />
                        </div>
                      )}

                      {/* Order financial calculation panel */}
                      <div className="bg-stone-100 p-4 rounded-2xl border border-stone-200 mt-4 space-y-2">
                        <div className="flex justify-between text-xs text-stone-500">
                          <span>Delicacies Subtotal</span>
                          <span>₹{totalPrice}</span>
                        </div>
                        <div className="flex justify-between text-xs text-stone-500">
                          <span>Counter Dispatch Charge</span>
                          <span className="text-emerald-600 font-bold">FREE</span>
                        </div>
                        <div className="flex justify-between text-xs text-stone-500">
                          <span>Central Service Tax (CGST)</span>
                          <span>₹{Math.round(totalPrice * 0.05)}</span>
                        </div>
                        <div className="h-[1px] bg-stone-200 my-2"></div>
                        <div className="flex justify-between items-center">
                          <span className="text-sm font-black text-stone-800">Total Order Bill</span>
                          <span className="text-xl font-black text-orange-600">₹{totalPrice + Math.round(totalPrice * 0.05)}</span>
                        </div>
                      </div>

                      {/* Loyalty Points Tracker */}
                      <div className="bg-amber-500/5 border border-amber-500/20 p-4 rounded-2xl space-y-1.5 text-left mt-3">
                        <div className="flex justify-between items-center">
                          <span className="text-xs font-black text-amber-800 uppercase tracking-wider">🏆 Loyalty Points For This Basket</span>
                          <span className="text-stone-900 text-xs font-bold bg-amber-500/25 px-2 py-0.5 rounded-lg border border-amber-500/10">+{Math.floor(totalPrice / 10)} PTS</span>
                        </div>
                        <p className="text-[10px] text-stone-500 leading-normal">
                          This order adds <span className="font-bold text-amber-800">{Math.floor(totalPrice / 10)} loyalty points</span> to your total club balance of <span className="font-bold text-amber-800">{loyaltyPoints} PTS</span>.
                        </p>
                      </div>

                      {/* Bottom Pay and checkout buttons */}
                      <button
                        type="submit"
                        className="w-full py-3.5 px-4 bg-gradient-to-r from-emerald-600 to-green-600 hover:from-emerald-700 hover:to-green-700 text-white font-black text-sm rounded-xl shadow-lg hover:shadow-xl transition-all duration-150 transform hover:-translate-y-0.5 active:translate-y-0 text-center"
                      >
                        Send Delicacies to Kitchen Counter
                      </button>
                    </form>
                  </div>
                </>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Invoice Success / Order Summary Receipt Overlay */}
      {isOrderCompleted && placedOrder && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-stone-900 text-white rounded-3xl overflow-hidden shadow-2xl border border-amber-500/20 max-h-[90vh] flex flex-col">
            
            {/* Stamp Success Message Header */}
            <div className="p-6 bg-gradient-to-br from-emerald-600 to-teal-700 text-center text-white shrink-0">
              <span className="text-5xl block mb-2 animate-bounce">✨</span>
              <h2 className="text-xl font-black uppercase tracking-wider">Order Dispatched to Counter!</h2>
              <p className="text-emerald-100 text-xs mt-1">Zayka Kitchen cooks are live-firing your street specialties now.</p>
            </div>

            {/* Real-time preparation countdown timer */}
            <div className="bg-stone-950 p-4 border-b border-stone-800 text-center shrink-0">
              <div className="flex justify-between items-center mb-2">
                <span className="text-[10px] text-stone-400 font-bold uppercase tracking-wider">Est. Cooking Progress</span>
                <button
                  onClick={() => setSpeedMultiplier(prev => prev === 1 ? 10 : 1)}
                  className={`text-[10px] px-2 py-1 rounded-md font-bold transition-all ${
                    speedMultiplier > 1 
                      ? "bg-amber-500/25 border border-amber-500 text-amber-300 animate-pulse" 
                      : "bg-stone-800 text-stone-400 border border-transparent"
                  }`}
                >
                  {speedMultiplier > 1 ? "⚡ Turbo 10x" : "🐢 Normal 1x"}
                </button>
              </div>

              <div className="flex justify-between items-center mb-3">
                <div className="text-left">
                  <p className="text-2xl font-black tracking-tight text-amber-450 text-amber-300">
                    {timeLeft > 0 ? (
                      `⏱️ ${Math.floor(timeLeft / 60).toString().padStart(2, '0')}:${(timeLeft % 60).toString().padStart(2, '0')}`
                    ) : (
                      "🎉 READY TO SERVE!"
                    )}
                  </p>
                  <p className="text-[10px] text-stone-400">Remaining prepare estimate</p>
                </div>
                
                <div className="text-right">
                  <span className="text-lg font-black text-white">{Math.round(progressVal * 100)}%</span>
                  <p className="text-[10px] text-stone-400">Chef Queue Status</p>
                </div>
              </div>

              {/* Progress bar */}
              <div className="w-full bg-stone-800 rounded-full h-2 overflow-hidden mb-2">
                <div 
                  className={`h-full rounded-full transition-all duration-300 ${timeLeft === 0 ? 'bg-emerald-500' : 'bg-orange-500'}`} 
                  style={{ width: `${progressVal * 100}%` }}
                ></div>
              </div>

              <p className="text-[11px] text-amber-100/90 font-medium italic truncate">
                {getStatusText()}
              </p>
            </div>

            {/* Vintage Paper Style Billing Roll Scroll view */}
            <div className="flex-1 overflow-y-auto bg-white text-stone-800 p-6 font-mono text-xs">
              <div className="text-center space-y-1 mb-4">
                <p className="font-extrabold text-sm text-stone-900">GRAND PLAZA HOTELS & RESORTS</p>
                <p className="text-[10px] text-stone-500">Zayka Fast Food Counter Lobby Sector</p>
                <p className="text-[10px] text-stone-500">Kolkata, West Bengal - India</p>
              </div>

              {/* Dashed line */}
              <div className="border-t border-dashed border-stone-300 my-3"></div>

              {/* Ticket details */}
              <div className="space-y-1.5 text-stone-600">
                <div className="flex justify-between">
                  <span>ORDER REF:</span>
                  <span className="font-bold text-stone-900">{placedOrder.orderId}</span>
                </div>
                <div className="flex justify-between">
                  <span>RECEIVER:</span>
                  <span className="font-bold text-stone-900">{placedOrder.guestName}</span>
                </div>
                <div className="flex justify-between">
                  <span>DISPATCH STALL:</span>
                  <span className="font-bold text-stone-900">{placedOrder.deliveryMode === 'Room' ? '🏢 Room Delivery' : '🛋️ Lobby Table'}</span>
                </div>
                <div className="flex justify-between">
                  <span>TARGET POINT:</span>
                  <span className="font-bold text-stone-900">{placedOrder.targetLocation}</span>
                </div>
                <div className="flex justify-between">
                  <span>TIME SENT:</span>
                  <span className="font-bold text-stone-900">{placedOrder.timestamp}</span>
                </div>
              </div>

              {/* Dashed line */}
              <div className="border-t border-dashed border-stone-300 my-3"></div>

              {/* Itemized summary rows */}
              <div className="space-y-2 mt-4">
                <div className="grid grid-cols-12 font-black text-stone-500 text-[10px]">
                  <span className="col-span-8">ITEM & QTY</span>
                  <span className="col-span-4 text-right">TOTAL</span>
                </div>

                {placedOrder.items.map((item, idx) => (
                  <div key={idx} className="grid grid-cols-12 text-stone-700">
                    <div className="col-span-8 flex items-baseline gap-1.5">
                      <span>{item.qty}x</span>
                      <span className="font-bold text-stone-800">{item.name}</span>
                    </div>
                    <span className="col-span-4 text-right font-bold text-stone-900">₹{item.total}</span>
                  </div>
                ))}
              </div>

              {/* Dashed line */}
              <div className="border-t border-dashed border-stone-300 my-4"></div>

              {/* Price Calculation and Tax details */}
              <div className="space-y-1.5 text-stone-600">
                <div className="flex justify-between">
                  <span>SUBTOTAL BILL</span>
                  <span>₹{placedOrder.totalBill}</span>
                </div>
                <div className="flex justify-between">
                  <span>VAT & CGST TAX (5%)</span>
                  <span>₹{Math.round(placedOrder.totalBill * 0.05)}</span>
                </div>
                <div className="flex justify-between text-base font-black text-stone-900 pt-2 border-t border-stone-100">
                  <span>GRAND TOTAL</span>
                  <span className="text-orange-600">₹{placedOrder.totalBill + Math.round(placedOrder.totalBill * 0.05)}</span>
                </div>
              </div>

              <div className="text-center mt-6 text-[10px] text-stone-400 font-sans italic">
                <p>⚠️ Cooking starts fresh once order arrives in kitchen logs.</p>
                <p className="mt-1">Thanks for ordering from Grand Plaza Lobby Counters!</p>
              </div>

            </div>

            {/* Bottom complete dismissing button */}
            <div className="p-4 bg-stone-800 flex justify-center shrink-0">
              <button 
                onClick={resetOrderFlow}
                className="w-full py-3 bg-emerald-600 hover:bg-emerald-700 text-white font-black text-sm rounded-2xl shadow transition"
              >
                Order Something Else
              </button>
            </div>
          </div>
        </div>
      )}

    </div>
  );
}
