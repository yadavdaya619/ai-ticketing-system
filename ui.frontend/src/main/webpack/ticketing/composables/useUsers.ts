import { ref, Ref } from 'vue';
import { User } from '../api/types';
import { listUsers } from '../api/users';

const users: Ref<User[]> = ref([]);
let loaded = false;

export function useUsers() {
  async function fetchUsers(): Promise<void> {
    if (loaded) { return; }
    users.value = await listUsers();
    loaded = true;
  }
  return { users, fetchUsers };
}
