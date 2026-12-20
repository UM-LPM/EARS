package org.um.feri.ears.algorithms.so.pso;

import org.um.feri.ears.algorithms.AlgorithmInfo;
import org.um.feri.ears.algorithms.Author;
import org.um.feri.ears.algorithms.NumberAlgorithm;
import org.um.feri.ears.problems.DoubleProblem;
import org.um.feri.ears.problems.NumberSolution;
import org.um.feri.ears.problems.StopCriterionException;
import org.um.feri.ears.problems.Task;
import org.um.feri.ears.util.annotation.AlgorithmParameter;
import org.um.feri.ears.util.random.RNG;

import java.util.ArrayList;
import java.util.List;

/**
 * Standard Particle Swarm Optimization (PSO) as defined by Bratton and Kennedy (2007):
 * ring topology, 50 particles, constricted velocity update (omega = 0.72984,
 * c1 = c2 = 2.05 * 0.72984). A particle that leaves the search space keeps its position
 * and velocity and is not evaluated until it returns.
 * <p>
 * Choices the standard leaves open: initial velocities are random, (U(lower, upper) - x) / 2
 * in each dimension, and the velocity is limited to 10 times the search range in each
 * dimension (the value used in Bratton's PhD thesis, 2010).
 * <p>
 * Difference from the standard: positions are initialized uniformly over the whole search space,
 * so the optimum should not be at its center (e.g. use shifted functions).
 */
public class PSO extends NumberAlgorithm {

    @AlgorithmParameter(name = "population size")
    private int popSize;
    @AlgorithmParameter(
            name = "omega",
            description = "inertia weight"
    )
    private double omega;
    @AlgorithmParameter(
            name = "c1",
            description = "cognitive coefficient (acceleration constant)"
    )
    private double c1;
    @AlgorithmParameter(
            name = "c2",
            description = "social coefficient (acceleration constant)"
    )
    private double c2;

    private static final double V_MAX_FACTOR = 10; // velocity limit as a multiple of the search range

    private ArrayList<PsoSolution> population;
    private NumberSolution<Double> gBest; //global best

    public PSO() {
        this(50);
    }

    //c1 = c2 = 1.496172
    public PSO(int popSize) {
        this(popSize, 0.72984, 2.05 * 0.72984, 2.05 * 0.72984);
    }

    public PSO(int popSize, double om, double c1, double c2) {
        super();
        this.popSize = popSize;
        this.omega = om;
        this.c1 = c1;
        this.c2 = c2;
        setDebug(debug);  //EARS prints some debug info
        ai = new AlgorithmInfo("PSO", "Particle Swarm Optimization",
                "@inproceedings{bratton2007defining,\n" +
                        "  title={Defining a standard for particle swarm optimization},\n" +
                        "  author={Bratton, Daniel and Kennedy, James},\n" +
                        "  booktitle={2007 IEEE swarm intelligence symposium},\n" +
                        "  pages={120--127},\n" +
                        "  year={2007},\n" +
                        "  organization={IEEE}\n" +
                        "}"
        );
        au = new Author("Miha", "miha.ravber@um.si");
    }

    @Override
    public NumberSolution<Double> execute(Task<NumberSolution<Double>, DoubleProblem> task) throws StopCriterionException {
        this.task = task;
        initPopulation();
        updateLocalBest();
        double[] interval = task.problem.getInterval();
        List<Double> velocity;
        while (!task.isStopCriterion()) {
            for (int i = 0; i < popSize; i++) {
                velocity = new ArrayList<>(task.problem.getNumberOfDimensions());
                for (int d = 0; d < task.problem.getNumberOfDimensions(); d++) {
                    double v = omega * (
                            population.get(i).velocity.get(d)) +
                            c1 * RNG.nextDouble() * (population.get(i).pBest.getValue(d) - population.get(i).getValue(d)) +
                            c2 * RNG.nextDouble() * (population.get(i).lBest.getValue(d) - population.get(i).getValue(d));
                    double vMax = V_MAX_FACTOR * interval[d];
                    velocity.add(Math.max(-vMax, Math.min(vMax, v)));
                }
                population.get(i).updatePosition(velocity);

                // Particles outside the search space keep flying and are not evaluated
                if (!task.problem.isFeasible(population.get(i))) continue;

                task.eval(population.get(i));
                if (task.problem.isFirstBetter(population.get(i), population.get(i).pBest))
                    population.get(i).pBest = new PsoSolution(population.get(i));

                if (task.problem.isFirstBetter(population.get(i), gBest)) gBest = new PsoSolution(population.get(i));
                if (task.isStopCriterion()) break;
            }
            updateLocalBest();
            task.incrementNumberOfIterations();
        }
        return gBest;
    }

    /**
     * Ring topology (lbest), variant based on CURRENT positions.
     * Sets lBest to the best current position among the particle and its
     * left and right neighbors. The personal bests (pBest) are not used, so
     * lBest can get worse from one iteration to the next.
     * NOTE: this differs from standard PSO (Bratton and Kennedy, 2007).
     *
     * Adapted from: S. Chen, "Source code for an implementation of Standard
     * Particle Swarm Optimization - revised",
     * https://www.researchgate.net/publication/259643342
     */
    /*private void updateLocalBest() {
        int popSize = population.size();

        // Particle 1's neighbors (circular indexing)
        PsoSolutionv2 sm1 = population.get(popSize - 1); // Neighbor on the left
        PsoSolutionv2 sm2 = population.get(0);           // Self
        PsoSolutionv2 sm3 = population.get(1);           // Neighbor on the right

        PsoSolutionv2 bestNeighbor;
        if (task.problem.isFirstBetter(sm1, sm2)) {
            bestNeighbor = task.problem.isFirstBetter(sm1, sm3) ? sm1 : sm3;
        } else {
            bestNeighbor = task.problem.isFirstBetter(sm2, sm3) ? sm2 : sm3;
        }
        population.get(0).lBest = new PsoSolutionv2(bestNeighbor);

        // For particles 2 to popSize-1
        for (int i = 1; i < popSize - 1; i++) {
            sm1 = population.get(i - 1); // Left neighbor
            sm2 = population.get(i);     // Self
            sm3 = population.get(i + 1); // Right neighbor

            if (task.problem.isFirstBetter(sm1, sm2)) {
                bestNeighbor = task.problem.isFirstBetter(sm1, sm3) ? sm1 : sm3;
            } else {
                bestNeighbor = task.problem.isFirstBetter(sm2, sm3) ? sm2 : sm3;
            }
            population.get(i).lBest = new PsoSolutionv2(bestNeighbor);
        }

        // Particle popSize's neighbors (circular indexing)
        sm1 = population.get(popSize - 2); // Neighbor on the left
        sm2 = population.get(popSize - 1); // Self
        sm3 = population.get(0);           // Neighbor on the right

        if (task.problem.isFirstBetter(sm1, sm2)) {
            bestNeighbor = task.problem.isFirstBetter(sm1, sm3) ? sm1 : sm3;
        } else {
            bestNeighbor = task.problem.isFirstBetter(sm2, sm3) ? sm2 : sm3;
        }
        population.get(popSize - 1).lBest = new PsoSolutionv2(bestNeighbor);
    }*/

    /**
     * Ring topology (lbest), variant based on PERSONAL BESTS (pBest).
     * Sets lBest to the best position found so far by the particle or its
     * left and right neighbors. It is updated once per iteration, after all
     * particles have moved (synchronous update).
     *
     * Follows the standard PSO definition: D. Bratton and J. Kennedy,
     * "Defining a Standard for Particle Swarm Optimization", IEEE Swarm
     * Intelligence Symposium, 2007, pp. 120-127,
     * https://doi.org/10.1109/SIS.2007.368035
     */
    private void updateLocalBest() {
        int neighborhoodSize = 3; // Define the size of the neighborhood

        for (int i = 0; i < population.size(); i++) {
            PsoSolution bestNeighbor = population.get(i).pBest;
            for (int offset = -neighborhoodSize / 2; offset <= neighborhoodSize / 2; offset++) {
                int neighborIndex = (i + offset + population.size()) % population.size(); // Circular neighborhood
                if (task.problem.isFirstBetter(population.get(neighborIndex).pBest, bestNeighbor)) {
                    bestNeighbor = population.get(neighborIndex).pBest;
                }
            }
            population.get(i).lBest = bestNeighbor;
        }
    }

    private void initPopulation() throws StopCriterionException {
        population = new ArrayList<>();
        for (int i = 0; i < popSize; i++) {
            if (task.isStopCriterion()) break;
            population.add(new PsoSolution(task));
            if (i == 0) gBest = new PsoSolution(population.get(0));
            else if (task.problem.isFirstBetter(population.get(i), gBest)) gBest = new PsoSolution(population.get(i));
        }
    }

    @Override
    public void resetToDefaultsBeforeNewRun() {

    }
}