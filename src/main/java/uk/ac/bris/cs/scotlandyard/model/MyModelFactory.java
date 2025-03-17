package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableSet;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import java.util.ArrayList;
import java.util.Set;

/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {
	ArrayList<Model.Observer> observers = new ArrayList<>();

	@Nonnull @Override public Model build(GameSetup setup,
	                                      Player mrX,
	                                      ImmutableList<Player> detectives) {

		// TODO
		throw new RuntimeException("Implement");


	}
	@Nonnull
	Board getCurrentBoard() {return null;}

	void registerObserver(@Nonnull Model.Observer observer) {
		if (observers.contains(observer)) throw new IllegalArgumentException("cannot add observer twice");
		else {
			observers.add(observer);
		}
	}
	void unregisterObserver(@Nonnull Model.Observer observer) {
		if (!observers.contains(observer)) throw new IllegalArgumentException("can't remove nonexistent observer");
		else {
			observers.remove(observer);
		}
	}
	@Nonnull
	ImmutableSet<Model.Observer> getObservers() {
		ImmutableSet<Model.Observer> observersNew = observers.stream()
				.collect(ImmutableSet.toImmutableSet());
		return observersNew;
	}
	void chooseMove(@Nonnull Move move) {}

}
