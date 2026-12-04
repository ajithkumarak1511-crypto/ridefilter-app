const { shouldAcceptOrder } = require("./filterEngine");

const config = {
  priorityApp: "Rapido Captain",
  activeApps: {
    "Rapido Captain": true,
    "Ola Partner": true,
    "Porter": true,
    "Uber Driver": true
  },
  filters: {
    minFare: 80,
    maxFare: null,
    minPickupKm: 0,
    maxPickupKm: 3,
    minDropKm: 0,
    maxDropKm: null,
    acceptAfterSec: 1
  },
  goAreas: {
    onlyMyAreas: true,
    areas: [
      { name: "Anna Nagar", enabled: true },
      { name: "T. Nagar", enabled: true },
      { name: "Velachery", enabled: true },
      { name: "Adyar", enabled: true },
      { name: "Tambaram", enabled: true }
    ]
  }
};

console.log("Test 1 (₹95, 1.2km, Anna Nagar):", shouldAcceptOrder({
  app: "Rapido Captain", fare: 95, pickupKm: 1.2, dropKm: 4.8, area: "Anna Nagar"
}, config));

console.log("Test 2 (₹65, 1.0km, Anna Nagar):", shouldAcceptOrder({
  app: "Rapido Captain", fare: 65, pickupKm: 1.0, dropKm: 3.0, area: "Anna Nagar"
}, config));

console.log("Test 3 (₹90, 1.5km, Guindy):", shouldAcceptOrder({
  app: "Rapido Captain", fare: 90, pickupKm: 1.5, dropKm: 4.0, area: "Guindy"
}, config));
