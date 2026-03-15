const rideService = require("./rideservice");

exports.createRide = async (req, res, next) => {
    try {
        const ride = await rideService.createRide(req.user.id, req.body);
        res.status(201).json(ride);
    } catch (err) { next(err); }
};

exports.getNearbyRides = async (req, res, next) => {
    try {
        const rides = await rideService.getNearbyRides(req.user.id, req.query);
        res.json(rides);
    } catch (err) { next(err); }
};

exports.getMyRides = async (req, res, next) => {
    try {
        const rides = await rideService.getMyRides(req.user.id);
        res.json(rides);
    } catch (err) { next(err); }
};

exports.getRideById = async (req, res, next) => {
    try {
        const ride = await rideService.getRideById(req.params.id);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.updateRide = async (req, res, next) => {
    try {
        const ride = await rideService.updateRide(req.user.id, req.params.id, req.body);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.cancelRide = async (req, res, next) => {
    try {
        const ride = await rideService.cancelRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.deleteRide = async (req, res, next) => {
    try {
        const ride = await rideService.deleteRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.lockRide = async (req, res, next) => {
    try {
        const ride = await rideService.lockRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.completeRide = async (req, res, next) => {
    try {
        const ride = await rideService.completeRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) { next(err); }
};

exports.joinRide = async (req, res, next) => {
    try {
        const result = await rideService.joinRide(req.user.id, req.params.id, req.body);
        res.status(201).json(result);
    } catch (err) { next(err); }
};

exports.leaveRide = async (req, res, next) => {
    try {
        const result = await rideService.leaveRide(req.user.id, req.params.id);
        res.json(result);
    } catch (err) { next(err); }
};

exports.getJoinRequests = async (req, res, next) => {
    try {
        const requests = await rideService.getJoinRequests(req.user.id, req.params.id);
        res.json(requests);
    } catch (err) { next(err); }
};

exports.approveJoinRequest = async (req, res, next) => {
    try {
        const result = await rideService.approveJoinRequest(req.user.id, req.params.id, req.params.reqId);
        res.json(result);
    } catch (err) { next(err); }
};

exports.rejectJoinRequest = async (req, res, next) => {
    try {
        const result = await rideService.rejectJoinRequest(req.user.id, req.params.id, req.params.reqId);
        res.json(result);
    } catch (err) { next(err); }
};

exports.rateRide = async (req, res, next) => {
    try {
        const result = await rideService.rateRide(req.user.id, req.params.id, req.body);
        res.json(result);
    } catch (err) { next(err); }
};

exports.getRouteOptions = async (req, res, next) => {
    try {
        const routes = await rideService.computeRouteOptions(req.body);
        res.json({ routes });
    } catch (err) { next(err); }
};

