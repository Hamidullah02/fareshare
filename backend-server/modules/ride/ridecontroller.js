const rideService = require("./rideservice");

exports.createRide = async (req, res, next) => {
    try {
        const ride = await rideService.createRide(req.user.id, req.body);
        res.status(201).json(ride);
    } catch (err) {
        next(err);
    }
};

exports.getNearbyRides = async (req, res, next) => {
    try {
        const rides = await rideService.getNearbyRides(req.user.id, req.query);
        res.json(rides);
    } catch (err) {
        next(err);
    }
};

exports.getMyRides = async (req, res, next) => {
    try {
        const rides = await rideService.getMyRides(req.user.id);
        res.json(rides);
    } catch (err) {
        next(err);
    }
};

exports.getRideById = async (req, res, next) => {
    try {
        const ride = await rideService.getRideById(req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.updateRide = async (req, res, next) => {
    try {
        const ride = await rideService.updateRide(req.user.id, req.params.id, req.body);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.deleteRide = async (req, res, next) => {
    try {
        await rideService.deleteRide(req.user.id, req.params.id);
        res.status(204).send();
    } catch (err) {
        next(err);
    }
};

exports.startRide = async (req, res, next) => {
    try {
        const ride = await rideService.startRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.completeRide = async (req, res, next) => {
    try {
        const ride = await rideService.completeRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.cancelRide = async (req, res, next) => {
    try {
        const ride = await rideService.cancelRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.joinRide = async (req, res, next) => {
    try {
        const ride = await rideService.joinRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.leaveRide = async (req, res, next) => {
    try {
        const ride = await rideService.leaveRide(req.user.id, req.params.id);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.acceptJoinRequest = async (req, res, next) => {
    try {
        const ride = await rideService.acceptJoinRequest(req.user.id, req.params.id, req.params.reqId);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.rejectJoinRequest = async (req, res, next) => {
    try {
        const ride = await rideService.rejectJoinRequest(req.user.id, req.params.id, req.params.reqId);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};

exports.rateRide = async (req, res, next) => {
    try {
        const ride = await rideService.rateRide(req.user.id, req.params.id, req.body);
        res.json(ride);
    } catch (err) {
        next(err);
    }
};