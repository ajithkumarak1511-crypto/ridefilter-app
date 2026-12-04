function shouldAcceptOrder(order, config) {
  const { filters, goAreas, activeApps, priorityApp } = config;

  // 1. Selected app ON-la irukka nu check pannum
  if (!activeApps[order.app]) {
    return { accept: false, reason: `${order.app} is turned OFF` };
  }

  // 2. Fare check: minimum fare (e.g. 80) illa adhukku mela irundha accept; keela irundha skip
  if (filters.minFare !== null && order.fare < filters.minFare) {
    return { accept: false, reason: `Fare ₹${order.fare} below min ₹${filters.minFare}` };
  }
  if (filters.maxFare !== null && order.fare > filters.maxFare) {
    return { accept: false, reason: `Fare ₹${order.fare} above max ₹${filters.maxFare}` };
  }

  // 3. Pickup distance (km) check
  if (filters.minPickupKm !== null && order.pickupKm < filters.minPickupKm) {
    return { accept: false, reason: `Pickup ${order.pickupKm} km below min` };
  }
  if (filters.maxPickupKm !== null && order.pickupKm > filters.maxPickupKm) {
    return { accept: false, reason: `Pickup ${order.pickupKm} km above max` };
  }

  // 4. Drop distance (km) check
  if (filters.minDropKm !== null && order.dropKm < filters.minDropKm) {
    return { accept: false, reason: `Drop ${order.dropKm} km below min` };
  }
  if (filters.maxDropKm !== null && order.dropKm > filters.maxDropKm) {
    return { accept: false, reason: `Drop ${order.dropKm} km above max` };
  }

  // 5. Go Areas check: "Only my areas" ON-la irundha list-la irukkura areas mattum accept
  if (goAreas.onlyMyAreas) {
    const enabledAreas = goAreas.areas
      .filter((a) => a.enabled)
      .map((a) => a.name.trim().toLowerCase());

    const orderArea = (order.area || "").trim().toLowerCase();
    const matched = enabledAreas.some((areaName) => orderArea.includes(areaName));

    if (!matched) {
      return { accept: false, reason: `Area "${order.area}" not in Go Areas` };
    }
  }

  return {
    accept: true,
    delaySeconds: filters.acceptAfterSec,
    priority: order.app === priorityApp
  };
}

module.exports = { shouldAcceptOrder };
