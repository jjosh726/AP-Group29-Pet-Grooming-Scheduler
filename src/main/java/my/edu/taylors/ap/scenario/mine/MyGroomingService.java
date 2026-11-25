package my.edu.taylors.ap.scenario.mine;

import java.util.List;

public class MyGroomingService {

    private final List<GroomService> services;
    private final List<Breed> breeds;
    private final List<Groomer> groomers;
    private final MyGroomingRules rules;

    public MyGroomingService(
            List<GroomService> services,
            List<Breed> breeds,
            List<Groomer> groomers,
            MyGroomingRules rules
    ) {
        this.services = List.copyOf(services);
        this.breeds = List.copyOf(breeds);
        this.groomers = List.copyOf(groomers);
        this.rules = rules;
    }


}
