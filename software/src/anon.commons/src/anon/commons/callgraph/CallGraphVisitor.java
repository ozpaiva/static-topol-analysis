package anon.commons.callgraph;

import anon.commons.digraph.DigraphVisitor;
import anon.commons.digraph.DigraphVisitorListener;

public class CallGraphVisitor extends DigraphVisitor<Method,Call> {
	
	public static interface Decider {
		public boolean shouldVisitMethod(Method m);
	}
	
	public static interface Processor {
		public void processVisit(Method m);
	}
	
	private Decider decider;
	private Processor processor;

	DigraphVisitorListener<Method,Call> getListener() { 
		return new DigraphVisitorListener<Method,Call>() {
			@Override
			public void processNode(Method m) {
				processor.processVisit(m);
			}

			@Override
			public boolean shouldFollow(Call e) {
				return decider.shouldVisitMethod(e.tgt);
			}

			@Override
			public void processEdge(Call e) {

			}		
		};
	}
	
	public CallGraphVisitor(CallGraph g, Decider decider, Processor processor) {
		super(g,null);
		
		assert decider != null;
		assert processor != null;
		
		this.decider = decider;
		this.processor = processor;
	}

	public void begin(Method m) {
		startVisit(m);
	}
	
	
}
