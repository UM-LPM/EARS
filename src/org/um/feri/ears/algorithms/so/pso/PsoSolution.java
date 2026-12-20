package org.um.feri.ears.algorithms.so.pso;

import org.um.feri.ears.problems.DoubleProblem;
import org.um.feri.ears.problems.NumberSolution;
import org.um.feri.ears.problems.StopCriterionException;
import org.um.feri.ears.problems.Task;
import org.um.feri.ears.util.random.RNG;

import java.util.ArrayList;
import java.util.List;

public class PsoSolution extends NumberSolution<Double> {
    public PsoSolution pBest;
    public PsoSolution lBest;
    public List<Double> velocity;

    public PsoSolution(Task<NumberSolution<Double>, DoubleProblem> t) throws StopCriterionException {
        super(t.generateRandomEvaluatedSolution());

        velocity = new ArrayList<>(t.problem.getNumberOfDimensions());
        for (int i = 0; i < t.problem.getNumberOfDimensions(); i++) {
            double lower = t.problem.getLowerLimit(i);
            double upper = t.problem.getUpperLimit(i);
            velocity.add((RNG.nextDouble(lower, upper) - getValue(i)) / 2);
        }
        pBest = new PsoSolution(this);
    }

    public PsoSolution(NumberSolution<Double> solution) {
        super(solution);
    }

    public void updatePosition(List<Double> velocity) {
        for (int i = 0; i < velocity.size(); i++) {
            setValue(i, getValue(i) + velocity.get(i));
        }
        this.velocity = velocity;
    }
}
